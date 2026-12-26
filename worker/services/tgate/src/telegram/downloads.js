const client = require('./client')

const logger = require('../services/logger')

const fs = require('fs/promises')

async function downloadFile(
    remoteFileId
) {
    for (let attempt = 1; attempt <= 5; attempt++) {

        try {

            const file = await client.invoke({
                '@type': 'getRemoteFile',
                remote_file_id: remoteFileId
            })

            const downloaded = await download(file.id)

            logger.info({
                fileId: downloaded.fileId,
                remoteFileId: remoteFileId,
                path: downloaded.path,
            }, 'File downloaded')

            return downloaded

        } catch (err) {

            if (
                err.code === 400 &&
                attempt < 5
            ) {
                await new Promise(
                    resolve =>
                        setTimeout(
                            resolve,
                            150 * attempt
                        )
                )

                continue
            }

            logger.error({
                err,
                remoteFileId
            }, 'File download failed')

            throw err
        }
    }
}

async function download(fileId) {
    logger.info({ fileId }, 'Download started')

    const downloaded = await client.invoke({
        '@type': 'downloadFile',
        file_id: fileId,
        priority: 1
    })

    logger.info({
        fileId: downloaded.id,
        size: downloaded.size,
        expectedSize: downloaded.expected_size,
        local: downloaded.local,
        remote: downloaded.remote
    }, 'TDLib download request accepted')

    const file = await waitForFile(fileId)

    return {
        fileId,
        path: file.local.path,
        size: file.size
    }
}


async function waitForFile(fileId) {
    const timeoutMs = 60_000
    const intervalMs = 500
    const startGraceMs = 2_000

    const startedAt = Date.now()
    let lastState = null

    while (Date.now() - startedAt < timeoutMs) {
        const file = await client.invoke({
            '@type': 'getFile',
            file_id: fileId
        })

        const local = file.local

        lastState = {
            fileId: file.id,
            size: file.size,
            expectedSize: file.expected_size,
            path: local?.path,
            canBeDownloaded: local?.can_be_downloaded,
            isDownloadingActive: local?.is_downloading_active,
            isDownloadingCompleted: local?.is_downloading_completed,
            downloadedSize: local?.downloaded_size
        }

        if (local?.is_downloading_completed) {
            logger.info({
                fileId,
                size: file.size
            }, 'File download completed')

            return file
        }

        if (
            local?.is_downloading_active === false &&
            Date.now() - startedAt >= startGraceMs
        ) {
            logger.error(lastState, 'File download stopped unexpectedly')

            throw new Error(
                `File ${fileId} download stopped before completion`
            )
        }

        await new Promise(resolve =>
            setTimeout(resolve, intervalMs)
        )
    }

    logger.error(lastState, 'File download timeout')

    throw new Error(`File ${fileId} download timeout`)
}


async function removeFile(fileId) {
    logger.info({ fileId }, 'Removing file')

    const file = await client.invoke({
        '@type': 'getFile',
        file_id: fileId
    })

    const path = file.local?.path

    if (!path) {
        logger.info({ fileId }, 'File already gone')
        return
    }

    await fs.rm(path, { force: true })

    logger.info({
        fileId,
        path
    }, 'File removed')
}

module.exports = {
    downloadFile,
    removeFile
}
