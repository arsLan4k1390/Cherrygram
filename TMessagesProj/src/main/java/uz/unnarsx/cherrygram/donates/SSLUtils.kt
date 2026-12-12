/**
 * This is the source code of Cherrygram for Android.
 *
 * We do not and cannot prevent the use of our code,
 * but be respectful and credit the original author.
 *
 * Copyright github.com/arsLan4k1390, 2022-2026.
 *
 * Licensed under the GNU GPL v. 3 or later, with the additional terms
 * in ADDITIONAL_TERMS.md at the root of the repository.
 */

package uz.unnarsx.cherrygram.donates

import java.net.HttpURLConnection
import java.net.URL
import java.security.KeyStore
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocketFactory
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509TrustManager

object SSLUtils {

    val socketFactory: SSLSocketFactory by lazy {
        val tmf = TrustManagerFactory.getInstance(
            TrustManagerFactory.getDefaultAlgorithm()
        )

        // null → system CA only
        tmf.init(null as KeyStore?)

        val trustManager = tmf.trustManagers
            .filterIsInstance<X509TrustManager>()
            .first()

        val sslContext = SSLContext.getInstance("TLS")
        sslContext.init(null, arrayOf(trustManager), null)

        sslContext.socketFactory
    }

    fun openSecureConnection(url: URL): HttpURLConnection? {
        if (url.protocol != "https") {
            return null
        }

        val connection = url.openConnection() as HttpURLConnection

        if (connection is HttpsURLConnection) {
            connection.sslSocketFactory = socketFactory
        }

        connection.connectTimeout = 10000
        connection.readTimeout = 10000
//        connection.instanceFollowRedirects = false

        return connection
    }

}