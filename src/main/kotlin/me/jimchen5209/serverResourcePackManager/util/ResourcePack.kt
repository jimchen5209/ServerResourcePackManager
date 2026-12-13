/*
 * Server ResourcePack Manager
 * Copyright (C) 2025-2025
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package me.jimchen5209.serverResourcePackManager.util

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.FileNotFoundException
import java.io.IOException
import java.io.InputStream
import java.net.URI
import java.nio.ByteBuffer
import java.security.MessageDigest
import java.util.*

class ResourcePack private constructor(url: String) {
    companion object {
        suspend fun new(url: String): ResourcePack = withContext(Dispatchers.IO) { ResourcePack(url) }
    }

    val uri: URI = URI(url)
    val hash: String
    val uuid: UUID

    init {
        val (sha1, packUuid) = computeHashAndUuid(uri)
        this.hash = sha1
        this.uuid = packUuid
    }

    @Throws(FileNotFoundException::class)
    private fun computeHashAndUuid(uri: URI): Pair<String, UUID> {
        try {
            val sha1 = MessageDigest.getInstance("SHA-1")
            val md5 = MessageDigest.getInstance("MD5")
            openStream(uri).use { input ->
                val buf = ByteArray(8192)
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) {
                        break
                    }
                    sha1.update(buf, 0, read)
                    md5.update(buf, 0, read)
                }
            }
            return HexFormat.of().formatHex(sha1.digest()) to uuidFromMd5(md5.digest())
        } catch (e: IOException) {
            val ex = FileNotFoundException(e.toString())
            ex.initCause(e)
            throw ex
        }
    }

    private fun uuidFromMd5(md5Bytes: ByteArray): UUID {
        // Match UUID.nameUUIDFromBytes (RFC 4122 v3) without buffering the full file in RAM.
        md5Bytes[6] = (md5Bytes[6].toInt() and 0x0f or 0x30).toByte()
        md5Bytes[8] = (md5Bytes[8].toInt() and 0x3f or 0x80).toByte()
        val buf = ByteBuffer.wrap(md5Bytes)
        return UUID(buf.long, buf.long)
    }

    @Throws(IOException::class)
    private fun openStream(uri: URI): InputStream {
        return uri.toURL().openStream()
    }
}