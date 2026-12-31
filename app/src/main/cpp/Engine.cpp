#include <oboe/Oboe.h>
#include <android/log.h>
#include <jni.h>
#include <algorithm>
#include <array>
#include <atomic>
#include <cstdint>
#include <memory>
#include <vector>
#include "AudioEvents.h"

namespace {
constexpr int kKeys = 8;
constexpr int kSounds = 9 * kKeys;
constexpr int kVoices = 16;

struct Sample {
    std::vector<int16_t> pcm;
    int rate = 0;
    int loopStart = 0, loopEnd = 0;
    // Match the waveform at both ends before playback, away from attack and decay.
    void prepareLoop() {
        if (pcm.size() < 12000) return;
        constexpr int width = 960;
        const int start = pcm.size()/5;
        const int end = pcm.size()*3/5;
        double best = 1e30;
        for (int j=end; j<end+480; ++j) {
            double cost = 0;
            for (int i=0; i<width; i+=4) {
                double delta = pcm[start+i]-pcm[j+i];
                cost += delta*delta;
            }
            if (cost < best) { best = cost; loopEnd = j+width; }
        }
        loopStart = start+width;
        for (int i=0; i<width; ++i) {
            auto& value = pcm[loopEnd-width+i];
            value = (value*(width-i)+pcm[start+i]*i)/width;
        }
    }
};

using Bank = std::array<Sample, kSounds>;

struct Voice {
    int sound = -1;
    double pos = 0;
    double step = 0;
    float gain = 1;
    float release = 0;
    bool held = false;
};

// One producer (UI) and one consumer (audio). The bank is immutable while playing.
class Mixer final : public oboe::AudioStreamDataCallback, public oboe::AudioStreamErrorCallback {
    const std::shared_ptr<const Bank> bank;
    std::array<Voice, kVoices> voices{};
    AudioEvents events;
    unsigned nextVoice = 0;
public:
    std::atomic<bool> disconnected{false};
    std::atomic<int> waitUs{-1};
    explicit Mixer(std::shared_ptr<const Bank> samples) : bank(std::move(samples)) {}

    bool push(int sound, int64_t time) {
        return events.push(sound, time);
    }

    void onErrorAfterClose(oboe::AudioStream*, oboe::Result) override {
        disconnected.store(true);
    }

    oboe::DataCallbackResult onAudioReady(oboe::AudioStream* stream, void* data, int32_t frames) override {
        const int rate = stream->getSampleRate();
        events.drain([&] {
            for (auto& voice : voices) if (voice.sound >= 0)
                voice.release = 1.f / (rate * .006f);
        }, [&](const AudioEvents::Event& event) {
            // 0..71 one-shot, 72..143 held, -1 panic, -2..-9 individual key up.
            const bool held = event.sound >= kSounds;
            const int id = held ? event.sound-kSounds : event.sound;
            for (auto& voice : voices) {
                if (voice.sound < 0) continue;
                const int family = voice.sound / kKeys;
                if (id <= -2) {
                    if (voice.held && voice.sound%kKeys == -2-id && voice.release == 0)
                        voice.release = 1.f / (rate * (family == 0 || family == 3 ? .32f : .16f));
                    continue;
                }
                // Taper repeated strikes and the previous sustained wind/bow note.
                const bool sustained = family == 2 || (family >= 4 && family <= 6);
                if (id < 0 || voice.sound == id || (!voice.held && sustained && family == id / kKeys && voice.pos > rate*.04)) {
                    voice.release = 1.f / (rate * (id < 0 ? .006f : .035f));
                }
            }
            if (id < 0) return;
            auto& v = voices[nextVoice++ % kVoices];
            v = {id,0,static_cast<double>((*bank)[id].rate)/rate,1,0,held};
            if (event.sentNs > 0) {
                timespec now{};
                clock_gettime(CLOCK_MONOTONIC, &now);
                waitUs.store(static_cast<int>((int64_t(now.tv_sec)*1000000000+now.tv_nsec-event.sentNs)/1000));
            }
        });
        auto* out = static_cast<float*>(data);
        std::fill_n(out, frames, 0.f);
        for (auto& voice : voices) {
            if (voice.sound < 0) continue;
            const auto& sample = (*bank)[voice.sound];
            const auto& samples = sample.pcm;
            for (int j=0; j<frames; ++j) {
                if (voice.held && sample.loopEnd && voice.pos >= sample.loopEnd)
                    voice.pos -= sample.loopEnd-sample.loopStart;
                const auto n = static_cast<size_t>(voice.pos);
                if (n+1 >= samples.size() || voice.gain <= 0.f) {
                    voice.sound = -1;
                    break;
                }
                const float fraction = static_cast<float>(voice.pos-n);
                const float value = samples[n] + fraction*(samples[n+1]-samples[n]);
                out[j] += value * voice.gain * (.76f/32768.f);
                voice.gain -= voice.release;
                voice.pos += voice.step;
            }
        }
        for (int j=0;j<frames;++j) out[j] = std::clamp(out[j],-1.f,1.f);
        return oboe::DataCallbackResult::Continue;
    }
};

// The worker owns the stream and handles all blocking open/close calls. A fresh
// callback per stream lets a disconnected route finish teardown independently.
struct Engine {
    std::shared_ptr<Bank> samples = std::make_shared<Bank>();
    std::shared_ptr<Mixer> mixer;
    std::shared_ptr<oboe::AudioStream> stream;
    void close() {
        if (stream && !mixer->disconnected.load()) stream->close();
        stream.reset();
        mixer.reset();
    }
    bool open() {
        close();
        oboe::AudioStreamBuilder b;
        b.setUsage(oboe::Usage::Game)
         ->setContentType(oboe::ContentType::Music)
         ->setChannelCount(1)
         ->setFormat(oboe::AudioFormat::Float)
         ->setFormatConversionAllowed(true)
         ->setChannelConversionAllowed(true)
         ->setPerformanceMode(oboe::PerformanceMode::LowLatency);
        for (auto mode: {oboe::SharingMode::Exclusive, oboe::SharingMode::Shared}) {
            mixer = std::make_shared<Mixer>(samples);
            b.setDataCallback(mixer)->setErrorCallback(mixer);
            b.setSharingMode(mode);
            if (b.openStream(stream) != oboe::Result::OK) { close(); continue; }
            stream->setBufferSizeInFrames(stream->getFramesPerBurst()*2);
            if (stream->requestStart() == oboe::Result::OK) {
                __android_log_print(ANDROID_LOG_INFO,"LittlePiano","Oboe %d Hz, burst=%d buffer=%d lowLatency=%d",
                    stream->getSampleRate(),stream->getFramesPerBurst(),stream->getBufferSizeInFrames(),
                    stream->getPerformanceMode()==oboe::PerformanceMode::LowLatency);
                return true;
            }
            close();
        }
        return false;
    }
    ~Engine() { close(); }
};

Engine* engine(jlong ptr) { return reinterpret_cast<Engine*>(ptr); }
}

#define JNI_METHOD(name) Java_com_hui_littlepiano_FastAudio_##name
extern "C" JNIEXPORT jlong JNICALL JNI_METHOD(create)(JNIEnv*, jobject) {
    return reinterpret_cast<jlong>(new Engine);
}

extern "C" JNIEXPORT void JNICALL JNI_METHOD(load)(JNIEnv* env,jobject,jlong ptr,jint id,
                                                    jbyteArray bytes,jint rate) {
    auto& s = (*engine(ptr)->samples)[id];
    auto length = env->GetArrayLength(bytes)-44;
    s.pcm.resize(length/2);
    env->GetByteArrayRegion(bytes,44,length,reinterpret_cast<jbyte*>(s.pcm.data()));
    s.rate = rate;
    const int family = id/kKeys;
    if (family == 2 || (family >= 4 && family <= 6)) s.prepareLoop();
}

extern "C" JNIEXPORT jboolean JNICALL JNI_METHOD(start)(JNIEnv*,jobject,jlong ptr) {
    return engine(ptr)->open();
}

extern "C" JNIEXPORT jboolean JNICALL JNI_METHOD(post)(JNIEnv*,jobject,jlong ptr,jint id,jlong sentNs) {
    auto& mixer = *engine(ptr)->mixer;
    return !mixer.disconnected.load() && id < 2*kSounds && mixer.push(id,sentNs);
}

extern "C" JNIEXPORT jint JNICALL JNI_METHOD(status)(JNIEnv*,jobject,jlong ptr) {
    auto& mixer = *engine(ptr)->mixer;
    return mixer.disconnected.load() ? -2 : mixer.waitUs.exchange(-1);
}

extern "C" JNIEXPORT void JNICALL JNI_METHOD(stop)(JNIEnv*,jobject,jlong ptr) {
    engine(ptr)->close();
}

extern "C" JNIEXPORT void JNICALL JNI_METHOD(destroy)(JNIEnv*,jobject,jlong ptr) {
    delete engine(ptr);
}
