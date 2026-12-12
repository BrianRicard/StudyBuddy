// Start directly in after-homework play. Never replace a saved room on reload.
export function withCompletedHomework(page) {
    return page.addInitScript(() => {
        const key = 'studybuddy-studio-v1'
        if (localStorage.getItem(key) !== null) return
        const room = { day: new Date().toDateString(), homeworkDone: ['dictee', 'tables'] }
        localStorage.setItem(key, JSON.stringify(room))
    })
}

// A tap or result screen can precede the storage write. Queue the read behind
// any pending saves, including the last answer in a round.
export function readSavedRoom(page) {
    return page.evaluate(() => {
        const key = 'studybuddy-studio-v1'
        const read = () => JSON.parse(localStorage.getItem(key))
        return navigator.locks ? navigator.locks.request(key, read) : read()
    })
}
