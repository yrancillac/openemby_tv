package com.xxxx.emby_tv.data.remote

import android.content.Context
import android.util.Log
import com.xxxx.emby_tv.R
import okhttp3.OkHttpClient
import java.security.KeyStore
import java.security.cert.CertificateException
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509TrustManager

/**
 * Fork: old Android versions (e.g. Android 6 on the projector) miss recent root certificates,
 * so HTTPS to GitHub's download servers fails with "Trust anchor for certification path not found".
 * This trusts the device's own roots first, then a bundled copy of the Mozilla root store.
 * Certificates are still fully verified: nothing is "trust all".
 */
object ModernRoots {
    private const val TAG = "ModernRoots"

    private fun defaultTm(ks: KeyStore?): X509TrustManager {
        val tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm())
        tmf.init(ks)
        return tmf.trustManagers.filterIsInstance<X509TrustManager>().first()
    }

    @Volatile private var cached: X509TrustManager? = null

    fun trustManager(context: Context): X509TrustManager {
        cached?.let { return it }
        val system = defaultTm(null)
        val bundled = try {
            val cf = CertificateFactory.getInstance("X.509")
            val ks = KeyStore.getInstance(KeyStore.getDefaultType()).apply { load(null, null) }
            context.resources.openRawResource(R.raw.mozilla_roots).use { input ->
                cf.generateCertificates(input).forEachIndexed { i, c -> ks.setCertificateEntry("moz$i", c) }
            }
            defaultTm(ks)
        } catch (e: Exception) {
            Log.w(TAG, "bundled roots", e)
            null
        }
        val tm = object : X509TrustManager {
            override fun checkClientTrusted(chain: Array<X509Certificate>, authType: String) = system.checkClientTrusted(chain, authType)
            override fun checkServerTrusted(chain: Array<X509Certificate>, authType: String) {
                try {
                    system.checkServerTrusted(chain, authType)
                } catch (e: CertificateException) {
                    bundled?.checkServerTrusted(chain, authType) ?: throw e
                }
            }
            override fun getAcceptedIssuers(): Array<X509Certificate> =
                system.acceptedIssuers + (bundled?.acceptedIssuers ?: emptyArray())
        }
        cached = tm
        return tm
    }

    fun apply(context: Context, builder: OkHttpClient.Builder): OkHttpClient.Builder {
        val tm = trustManager(context)
        val ssl = SSLContext.getInstance("TLS").apply { init(null, arrayOf(tm), null) }
        return builder.sslSocketFactory(ssl.socketFactory, tm)
    }
}
