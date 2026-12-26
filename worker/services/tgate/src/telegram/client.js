const tdl = require('tdl')
const { getTdjson } = require('prebuilt-tdlib')
const logger = require('../services/logger')

tdl.configure({
    tdjson: getTdjson(),
})

tdl.setLogMessageCallback(4, (verbosityLevel, message) => {
    logger.info({
        verbosityLevel,
        message
    }, 'TDLib internal log')

    if (
        /error|failed|cancel|timeout|connection/i.test(message)
    ) {
        logger.error({
            verbosityLevel,
            message
        }, 'TDLib possible download failure')
    }
})

const client = tdl.createClient({
    apiId: Number(process.env.TELEGRAM_API_ID),
    apiHash: process.env.TELEGRAM_API_HASH,

    databaseDirectory: '/telegram-session/database',
    filesDirectory: '/telegram-session/files'
})


client.on('update', update => {
    if (update._ !== 'updateFile') return

    const file = update.file
    const local = file.local

    if (
        local?.is_downloading_active === false &&
        local?.is_downloading_completed === false
    ) {
        logger.error({
            fileId: file.id,
            size: file.size,
            expectedSize: file.expected_size,
            local,
            remote: file.remote
        }, 'TDLib download stopped without completion')
    }
})


client.on('error', err => {
    logger.error({ err }, 'TDLib client error')
})

module.exports = client
