#include "AudioEngine.h"
#include <algorithm>
#include <android/log.h>

#define LOG_TAG "KoraStudioAudio"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

namespace studiomusical {

AudioEngine::~AudioEngine() {
    stop();
}

void AudioEngine::setInputDeviceId(int32_t deviceId) {
    mInputDeviceId = deviceId;
    if (mInStream) {
        stopRecordingStream();
        startRecordingStream();
    }
}

void AudioEngine::setOutputDeviceId(int32_t deviceId) {
    mOutputDeviceId = deviceId;
    if (mOutStream) {
        mOutStream->stop();
        mOutStream->close();
        mOutStream.reset();
        start();
    }
}

bool AudioEngine::start() {
    oboe::AudioStreamBuilder outBuilder;
    outBuilder.setDirection(oboe::Direction::Output)
        ->setPerformanceMode(oboe::PerformanceMode::LowLatency)
        ->setSharingMode(oboe::SharingMode::Exclusive)
        ->setFormat(oboe::AudioFormat::Float)
        ->setChannelCount(kChannelCount)
        ->setSampleRate(kSampleRate)
        ->setDataCallback(this)
        ->setErrorCallback(this);

    if (mOutputDeviceId != oboe::kUnspecified) {
        outBuilder.setDeviceId(mOutputDeviceId);
    }

    oboe::Result result = outBuilder.openStream(mOutStream);
    if (result != oboe::Result::OK) {
        LOGE("Failed to open output stream: %s", oboe::convertToText(result));
        return false;
    }

    auto latencyResult = mOutStream->calculateLatencyMillis();
    if (latencyResult) {
        mLatencyMs.store(static_cast<int32_t>(latencyResult.value()), std::memory_order_relaxed);
    }

    result = mOutStream->requestStart();
    if (result != oboe::Result::OK) {
        LOGE("Failed to start output stream: %s", oboe::convertToText(result));
        return false;
    }

    LOGI("Oboe output stream started at %d Hz", mOutStream->getSampleRate());
    return true;
}

bool AudioEngine::startRecordingStream() {
    if (mInStream) return true;
    oboe::AudioStreamBuilder inBuilder;
    inBuilder.setDirection(oboe::Direction::Input)
        ->setPerformanceMode(oboe::PerformanceMode::LowLatency)
        ->setFormat(oboe::AudioFormat::Float)
        ->setChannelCount(1)
        ->setSampleRate(kSampleRate)
        ->setInputPreset(oboe::InputPreset::VoicePerformance)
        ->setDataCallback(this)
        ->setErrorCallback(this);

    if (mInputDeviceId != oboe::kUnspecified) {
        inBuilder.setDeviceId(mInputDeviceId);
    }

    oboe::Result result = inBuilder.openStream(mInStream);
    if (result != oboe::Result::OK) {
        LOGE("Failed to open input stream: %s", oboe::convertToText(result));
        return false;
    }
    result = mInStream->requestStart();
    if (result != oboe::Result::OK) {
        LOGE("Failed to start input stream: %s", oboe::convertToText(result));
        mInStream->close();
        mInStream.reset();
        return false;
    }
    mWriteIndex.store(0, std::memory_order_relaxed);
    mReadIndex.store(0, std::memory_order_relaxed);
    LOGI("Oboe input stream started");
    return true;
}

void AudioEngine::stopRecordingStream() {
    if (mInStream) {
        mInStream->stop();
        mInStream->close();
        mInStream.reset();
    }
}

void AudioEngine::stop() {
    stopRecordingStream();
    if (mOutStream) {
        mOutStream->stop();
        mOutStream->close();
        mOutStream.reset();
    }
}

void AudioEngine::setPlaying(bool playing) {
    mIsPlaying.store(playing, std::memory_order_relaxed);
    if (!playing) {
        mSampleCounter.store(0, std::memory_order_relaxed);
        mCurrentStep.store(0, std::memory_order_relaxed);
    }
}

void AudioEngine::setRecording(bool recording) {
    mIsRecording.store(recording, std::memory_order_relaxed);
    if (recording) {
        startRecordingStream();
    } else {
        stopRecordingStream();
    }
}

void AudioEngine::setMetronomeEnabled(bool enabled) {
    mMetronomeEnabled.store(enabled, std::memory_order_relaxed);
}

void AudioEngine::setBpm(float bpm) {
    mBpm.store(std::clamp(bpm, 40.0f, 240.0f), std::memory_order_relaxed);
}

void AudioEngine::setMasterVolume(float volume) {
    mMasterVolume.store(std::clamp(volume, 0.0f, 1.5f), std::memory_order_relaxed);
}

void AudioEngine::setMonitorEnabled(bool enabled) {
    mMonitorEnabled.store(enabled, std::memory_order_relaxed);
}

void AudioEngine::setAutoTuneAmount(float amount) {
    mAutoTuneAmount.store(std::clamp(amount, 0.0f, 1.0f), std::memory_order_relaxed);
}

void AudioEngine::setSequencerStep(int32_t track, int32_t step, bool active) {
    if (track >= 0 && track < kSeqTracks && step >= 0 && step < kSeqSteps) {
        mSeqGrid[track][step].store(active, std::memory_order_relaxed);
    }
}

void AudioEngine::loadTrackAudio(int32_t trackIndex, const float *data, int32_t numSamples) {
    if (trackIndex < 0 || trackIndex >= kMaxTracks || !data || numSamples <= 0) return;
    mTracks[trackIndex].hasAudio.store(false, std::memory_order_release);
    mTracks[trackIndex].samples.assign(data, data + numSamples);
    mTracks[trackIndex].hasAudio.store(true, std::memory_order_release);
}

void AudioEngine::setTrackParams(int32_t trackIndex, float volume, bool muted, bool solo) {
    if (trackIndex < 0 || trackIndex >= kMaxTracks) return;
    mTracks[trackIndex].volume.store(std::clamp(volume, 0.0f, 1.5f), std::memory_order_relaxed);
    mTracks[trackIndex].muted.store(muted, std::memory_order_relaxed);
    mTracks[trackIndex].solo.store(solo, std::memory_order_relaxed);
}

int32_t AudioEngine::readRecordedSamples(float *dest, int32_t maxSamples) {
    int32_t w = mWriteIndex.load(std::memory_order_acquire);
    int32_t r = mReadIndex.load(std::memory_order_relaxed);
    int32_t count = 0;
    while (r != w && count < maxSamples) {
        dest[count++] = mRecordBuffer[r];
        r = (r + 1) % kRecordBufferSize;
    }
    mReadIndex.store(r, std::memory_order_release);
    return count;
}

void AudioEngine::triggerPad(int32_t padIndex, float velocity) {
    for (auto &v : mVoices) {
        if (!v.active.load(std::memory_order_relaxed)) {
            v.phase = 0.0f;
            v.env = std::clamp(velocity, 0.1f, 1.0f);
            v.type = padIndex % 4;
            switch (v.type) {
                case 0: v.freq = 55.0f; v.decay = 0.9994f; break;
                case 1: v.freq = 180.0f; v.decay = 0.9988f; break;
                case 2: v.freq = 8000.0f; v.decay = 0.9975f; break;
                default:
                    v.freq = 220.0f * std::pow(2.0f, (padIndex % 12) / 12.0f);
                    v.decay = 0.9996f;
                    break;
            }
            v.active.store(true, std::memory_order_release);
            break;
        }
    }
}

float AudioEngine::nextNoise() {
    mNoiseSeed = mNoiseSeed * 1664525u + 1013904223u;
    return static_cast<float>(static_cast<int32_t>(mNoiseSeed)) / 2147483648.0f;
}

float AudioEngine::softClip(float x) {
    if (x > 0.95f) return 0.95f + 0.05f * std::tanh((x - 0.95f) * 20.0f);
    if (x < -0.95f) return -0.95f + 0.05f * std::tanh((x + 0.95f) * 20.0f);
    return x;
}

oboe::DataCallbackResult AudioEngine::onAudioReady(
    oboe::AudioStream *audioStream,
    void *audioData,
    int32_t numFrames) {

    if (audioStream == mInStream.get()) {
        const auto *in = static_cast<const float *>(audioData);
        float inPeak = 0.0f;
        int32_t w = mWriteIndex.load(std::memory_order_relaxed);
        for (int32_t i = 0; i < numFrames; ++i) {
            float s = in[i];
            inPeak = std::max(inPeak, std::abs(s));
            mRecordBuffer[w] = s;
            w = (w + 1) % kRecordBufferSize;
        }
        mWriteIndex.store(w, std::memory_order_release);
        mInputPeak.store(inPeak, std::memory_order_relaxed);
        return oboe::DataCallbackResult::Continue;
    }

    auto *out = static_cast<float *>(audioData);
    const bool playing = mIsPlaying.load(std::memory_order_relaxed);
    const bool metro = mMetronomeEnabled.load(std::memory_order_relaxed);
    const float bpm = mBpm.load(std::memory_order_relaxed);
    const float masterVol = mMasterVolume.load(std::memory_order_relaxed);

    const uint64_t samplesPerBeat = static_cast<uint64_t>((60.0f / bpm) * kSampleRate);
    const uint64_t samplesPerStep = std::max<uint64_t>(1, samplesPerBeat / 4);
    float peak = 0.0f;

    bool anySolo = false;
    for (int32_t t = 0; t < kMaxTracks; ++t) {
        if (mTracks[t].solo.load(std::memory_order_relaxed)) {
            anySolo = true;
            break;
        }
    }

    uint64_t counter = mSampleCounter.load(std::memory_order_relaxed);

    for (int32_t i = 0; i < numFrames; ++i) {
        float mix = 0.0f;

        if (playing) {
            // Multitrack audio playback (imported beat + recorded vocals)
            for (int32_t t = 0; t < kMaxTracks; ++t) {
                if (!mTracks[t].hasAudio.load(std::memory_order_acquire)) continue;
                bool muted = mTracks[t].muted.load(std::memory_order_relaxed);
                bool solo = mTracks[t].solo.load(std::memory_order_relaxed);
                if (muted || (anySolo && !solo)) continue;
                if (counter < mTracks[t].samples.size()) {
                    mix += mTracks[t].samples[counter] * mTracks[t].volume.load(std::memory_order_relaxed);
                }
            }

            // 16-step Sequencer trigger
            if (counter % samplesPerStep == 0) {
                int32_t step = static_cast<int32_t>((counter / samplesPerStep) % kSeqSteps);
                mCurrentStep.store(step, std::memory_order_relaxed);
                for (int32_t t = 0; t < kSeqTracks; ++t) {
                    if (mSeqGrid[t][step].load(std::memory_order_relaxed)) {
                        triggerPad(t, 0.85f);
                    }
                }
            }

            // Metronome click
            if (metro && samplesPerBeat > 0) {
                if (counter % samplesPerBeat == 0) {
                    mMetronomeEnv = 0.45f;
                    mMetronomePhase = 0.0f;
                    mMetronomeAccent = ((counter / samplesPerBeat) % 4 == 0);
                }
                if (mMetronomeEnv > 0.001f) {
                    float clickFreq = mMetronomeAccent ? 1200.0f : 800.0f;
                    mMetronomePhase += 2.0f * 3.14159265f * clickFreq / kSampleRate;
                    mix += std::sin(mMetronomePhase) * mMetronomeEnv;
                    mMetronomeEnv *= 0.996f;
                }
            }
            counter++;
        }

        // Polyphonic drum/synth voices
        for (auto &v : mVoices) {
            if (v.active.load(std::memory_order_acquire)) {
                float s = 0.0f;
                if (v.type == 0) {
                    float f = v.freq * (1.0f + 2.0f * v.env * v.env);
                    v.phase += 2.0f * 3.14159265f * f / kSampleRate;
                    s = std::sin(v.phase) * v.env;
                } else if (v.type == 1) {
                    v.phase += 2.0f * 3.14159265f * v.freq / kSampleRate;
                    s = (std::sin(v.phase) * 0.4f + nextNoise() * 0.6f) * v.env;
                } else if (v.type == 2) {
                    s = nextNoise() * v.env * 0.5f;
                } else {
                    v.phase += 2.0f * 3.14159265f * v.freq / kSampleRate;
                    s = std::sin(v.phase) * v.env * 0.6f;
                }
                mix += s;
                v.env *= v.decay;
                if (v.env < 0.0005f) {
                    v.active.store(false, std::memory_order_release);
                }
            }
        }

        mix = softClip(mix * masterVol);
        peak = std::max(peak, std::abs(mix));

        out[i * 2] = mix;
        out[i * 2 + 1] = mix;
    }

    if (playing) {
        mSampleCounter.store(counter, std::memory_order_relaxed);
    }
    mMasterPeak.store(peak, std::memory_order_relaxed);
    return oboe::DataCallbackResult::Continue;
}

void AudioEngine::onErrorAfterClose(oboe::AudioStream *audioStream, oboe::Result error) {
    LOGE("Oboe stream closed with error: %s", oboe::convertToText(error));
    if (error == oboe::Result::ErrorDisconnected && audioStream == mOutStream.get()) {
        start();
    }
}

} // namespace studiomusical
