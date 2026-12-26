const client = require('./client')

const logger = require('../services/logger')

async function getChannelByUsername(username) {
    const normalized = username.trim().replace(/^@/, '')

    console.log('Searching public chat:', { username,  normalized  })

    try {
        const channel = await client.invoke({
            '@type': 'searchPublicChat',
            username: normalized
        })

        return {
            id: channel.id,
            title: channel.title,
            username: normalized,
            type: channel.type?.['@type'] || null
        }
    } catch (err) {
        logger.error('searchPublicChat failed:', {
            username: normalized,
            message: err.message,
            code: err.code,
            stack: err.stack
        })

        throw err
    }
}

module.exports = {
    getChannelByUsername
}
