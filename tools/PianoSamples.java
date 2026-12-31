import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.sound.sampled.*;
import java.io.ByteArrayInputStream;
import static java.lang.Math.*;

// Run once with "java tools/PianoSamples.java". The generated WAVs ship with the app.
class PianoSamples {
    // The six sampled voices are managed only by prepare_recordings.py.
    static double instrument(String name, double f, double t, double noise) {
        double phase = 2 * PI * f * t;
        switch (name) {
            case "drum":
                double bend = phase + .009*f*(1-exp(-t*110));
                return (1-exp(-t*1400)) * (.99*sin(bend)*exp(-t*8)
                    + .4*sin(1.59*bend)*exp(-t*19) + noise*.43*exp(-t*69));
            case "box":
                return (1-exp(-t*1200))*(sin(phase)*exp(-3*t) + .42*sin(3.001*phase)*exp(-4*t)
                    + .36*sin(5.42*phase)*exp(-7*t) + .18*sin(8.22*phase)*exp(-17*t));
            case "marimba":
                return (1-exp(-t*680))*(sin(phase)*exp(-5.5*t)+.55*sin(4*phase)*exp(-17*t)
                    +.22*sin(9.25*phase)*exp(-28*t));
            default: throw new IllegalArgumentException(name);
        }
    }

    static void writeVoice(Path folder, String name, int key, double hz) throws Exception {
        int rate = 24000;
        double[] signal = new double[rate*14/10];
        var random = new java.util.Random(33+key);
        double peak = 0, energy = 0;
        for(int i=0;i<signal.length;i++) {
            double t = i/(double)rate;
            double v = instrument(name,hz,t,2*random.nextDouble()-1) * min(1,(1.4-t)*10);
            signal[i] = v;
            peak = max(peak,abs(v));
            energy += v*v;
        }
        double gain = min(25000/peak, 3600/sqrt(energy/signal.length));
        var buffer = ByteBuffer.allocate(2*signal.length).order(ByteOrder.LITTLE_ENDIAN);
        for(double v: signal) buffer.putShort((short)round(gain*v));
        var fmt = new AudioFormat(rate,16,1,true,false);
        var audio = new AudioInputStream(new ByteArrayInputStream(buffer.array()),fmt,signal.length);
        AudioSystem.write(audio,AudioFileFormat.Type.WAVE,folder.resolve(name+key+".wav").toFile());
    }

    public static void main(String[] args) throws Exception {
        var folder = Files.createDirectories(Path.of("app/src/main/res/raw"));
        int index = 0;
        for (int step : new int[]{0, 2, 4, 5, 7, 9, 11, 12}) {
            double hz = 440 * pow(2, (step - 9) / 12.0);
            index++;
            for (String voice : new String[]{"drum","box","marimba"})
                writeVoice(folder, voice, index, hz);
        }
    }
}
