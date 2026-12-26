const { getChannelByUsername } = require('./channels')

async function initializeChannel() {
    const username = process.env.TELEGRAM_CHANNEL_NAME

    if (!username) {
        throw new Error('TELEGRAM_CHANNEL_NAME is required')
    }

    const channel = await getChannelByUsername(username)

    return channel.id
}

module.exports = {
    initializeChannel

}
