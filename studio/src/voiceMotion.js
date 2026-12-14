// The recorded envelope has one digit every 50 ms. Between samples blend
// smoothly. A pause inside a line closes the mouth, silence restores the pose.
export function mouthOpening(track, seconds) {
    const frame = seconds * 20
    const i = Math.floor(frame)
    if (i < 0 || i >= track.length - 1) return null
    const fraction = frame - i
    return (track[i] * (1 - fraction) + track[i + 1] * fraction) / 9
}
