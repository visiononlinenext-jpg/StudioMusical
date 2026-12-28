#pragma once

#include <oboe/Oboe.h>
#include <atomic>
#include <array>
#include <vector>
#include <mutex>
#include <cmath>
#include <cstdint>

namespace studiomusical {

constexpr int32_t kSampleRate = 48000;
constexpr int32_t kChannelCount = 2;
constexpr int32_t kMaxVoices = 16;
constexpr int32_t kMaxTracks = 8;
constexpr int32_t kSeqTracks = 4;
constexpr int32_t kSeqSteps = 16;
constexpr int32_t kRecordBufferSize = 48000 * 10; // 10s lock-free ring buffer

struct SynthVoice {
    std::atomic<bool> active{false};
    float phase{0.0f};
    float freq{440.0f};
    float env{0.0f};
    float decay{0.9995f};
    int32_t type{0};
};

struct AudioTrackData {
    std::vector<float> samples;
    std::atomic<float> volume{0.85f};
    std::atomic<bool> muted{false};
    std::atomic<bool> solo{false};
    std::atomic<bool> hasAudio{false};
};

class AudioEngine : public oboe::AudioStreamDataCallback,
                    public oboe::AudioStreamErrorCallback {
public:
    AudioEngine() = default;
    ~AudioEngine();

    bool start();
    void stop();
    bool startRecordingStream();
    void stopRecordingStream();

    void setInputDeviceId(int32_t deviceId);
    void setOutputDeviceId(int32_t deviceId);

    void setPlaying(bool playing);
    void setRecording(bool recording);
    void setMetronomeEnabled(bool enabled);
    void setBpm(float bpm);
    void setMasterVolume(float volume);
    void setMonitorEnabled(bool enabled);
    void setAutoTuneAmount(float amount);
    void triggerPad(int32_t padIndex, float velocity);
    void setSequencerStep(int32_t track, int32_t step, bool active);

    void loadTrackAudio(int32_t trackIndex, const float *data, int32_t numSamples);
    void setTrackParams(int32_t trackIndex, float volume, bool muted, bool solo);
    int32_t readRecordedSamples(float *dest, int32_t maxSamples);

    float getMasterPeak() const { return mMasterPeak.load(std::memory_order_relaxed); }
    float getInputPeak() const { return mInputPeak.load(std::memory_order_relaxed); }
    int32_t getLatencyMs() const { return mLatencyMs.load(std::memory_order_relaxed); }
    int32_t getCurrentStep() const { return mCurrentStep.load(std::memory_order_relaxed); }
    float getPlayheadSeconds() const {
        return static_cast<float>(mSampleCounter.load(std::memory_order_relaxed)) / kSampleRate;
    }

    oboe::DataCallbackResult onAudioReady(
        oboe::AudioStream *audioStream,
        void *audioData,
        int32_t numFrames) override;

    void onErrorAfterClose(oboe::AudioStream *audioStream, oboe::Result error) override;

private:
    std::shared_ptr<oboe::AudioStream> mOutStream;
    std::shared_ptr<oboe::AudioStream> mInStream;

    int32_t mInputDeviceId{oboe::kUnspecified};
    int32_t mOutputDeviceId{oboe::kUnspecified};

    std::atomic<bool> mIsPlaying{false};
    std::atomic<bool> mIsRecording{false};
    std::atomic<bool> mMetronomeEnabled{true};
    std::atomic<bool> mMonitorEnabled{false};
    std::atomic<float> mBpm{120.0f};
    std::atomic<float> mMasterVolume{0.85f};
    std::atomic<float> mAutoTuneAmount{0.5f};

    std::atomic<float> mMasterPeak{0.0f};
    std::atomic<float> mInputPeak{0.0f};
    std::atomic<int32_t> mLatencyMs{10};
    std::atomic<int32_t> mCurrentStep{0};
    std::atomic<uint64_t> mSampleCounter{0};

    float mMetronomeEnv{0.0f};
    float mMetronomePhase{0.0f};
    bool mMetronomeAccent{false};

    std::array<SynthVoice, kMaxVoices> mVoices;
    std::array<std::array<std::atomic<bool>, kSeqSteps>, kSeqTracks> mSeqGrid{};
    std::array<AudioTrackData, kMaxTracks> mTracks;
    uint32_t mNoiseSeed{22222};

    std::array<float, kRecordBufferSize> mRecordBuffer{};
    std::atomic<int32_t> mWriteIndex{0};
    std::atomic<int32_t> mReadIndex{0};

    float nextNoise();
    float softClip(float x);
};

} // namespace studiomusical
