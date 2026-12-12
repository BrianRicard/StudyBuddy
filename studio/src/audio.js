// Synthesize short, gentle cues locally. The second partial decays quickly,
// keeping low notes distinct on tablet speakers without a large audio pack.
export function soundBank(enabled) {
    let context
    function stop() {
        if (!context) return
        context.close()
        context = null
    }
    function play(notes = [540], duration = 0.15, spacing = 0.09) {
        if (!enabled() || document.hidden || !window.AudioContext) return
        context ??= new AudioContext()
        if (context.state === 'suspended') context.resume()
        const start = context.currentTime
        for (const [index, note] of notes.entries()) {
            for (const [ratio, volume, length] of [
                [1, 0.063, 1],
                [2.01, 0.014, 0.43],
            ]) {
                const osc = context.createOscillator(),
                    envelope = context.createGain()
                const t = start + index * spacing
                osc.frequency.value = note * ratio
                envelope.gain.setValueAtTime(0.0001, t)
                envelope.gain.exponentialRampToValueAtTime(volume, t + 0.008)
                envelope.gain.exponentialRampToValueAtTime(0.0001, t + duration * length)
                osc.connect(envelope).connect(context.destination)
                osc.start(t)
                osc.stop(t + duration * length + 0.01)
                osc.onended = () => {
                    osc.disconnect()
                    envelope.disconnect()
                }
            }
        }
    }
    function greet(pet) {
        const voices = {
            kitten: [520, 784, 698],
            puppy: [392, 587, 784],
            egg: [988, 880],
            chick: [1047, 1319, 1047],
            dragon: [294, 440, 588, 880],
            butterfly: [784, 1175, 1568],
        }
        play(voices[pet], 0.19, 0.067)
    }
    document.addEventListener('visibilitychange', () => {
        if (document.hidden) stop()
    })
    return { play, greet, stop }
}
