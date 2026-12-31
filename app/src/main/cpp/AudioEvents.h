#pragma once

#include <array>
#include <atomic>
#include <cstdint>

// Single UI producer and audio consumer. A failed stop invalidates older queued
// notes; the consumer releases all voices before accepting the new generation.
class AudioEvents {
public:
    struct Event { int sound; int64_t sentNs; unsigned generation; };

    bool push(int sound, int64_t time) {
        const auto index = write.load(std::memory_order_relaxed);
        const auto next = (index + 1) % events.size();
        if (next == read.load(std::memory_order_acquire)) {
            if (sound < 0) generation.fetch_add(1, std::memory_order_release);
            return sound < 0;
        }
        events[index] = {sound, time, generation.load(std::memory_order_relaxed)};
        write.store(next, std::memory_order_release);
        return true;
    }

    template<class Stop, class Play>
    void drain(Stop stop, Play play) {
        auto sync = [&] {
            const auto current = generation.load(std::memory_order_acquire);
            if (current != consumedGeneration) {
                stop();
                consumedGeneration = current;
            }
        };
        auto i = read.load(std::memory_order_relaxed);
        const auto end = write.load(std::memory_order_acquire);
        for (; i != end; i = (i + 1) % events.size()) {
            const auto event = events[i];
            sync();
            if (event.generation == consumedGeneration) play(event);
        }
        read.store(end, std::memory_order_release);
        sync();
    }

private:
    std::array<Event, 64> events{};
    std::atomic<unsigned> read{0}, write{0}, generation{0};
    unsigned consumedGeneration = 0;
};
