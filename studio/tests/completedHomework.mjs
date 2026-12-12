// Start directly in after-homework play. Never replace a saved room on reload.
export function withCompletedHomework(page) {
    return page.addInitScript(() => {
        const key = 'studybuddy-studio-v1'
        if (localStorage.getItem(key) !== null) return
        const room = { day: new Date().toDateString(), homeworkDone: ['dictee', 'tables'] }
        localStorage.setItem(key, JSON.stringify(room))
    })
}
