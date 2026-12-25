package com.agy.core;

import android.content.Context;

import com.agy.util.CoreUrl;
import com.agy.util.ProcessUtils;

import java.net.URL;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;
import javax.net.ssl.HostnameVerifier;
import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSession;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;

/** One-shot loopback HTTPS readiness probe accepting 2.43.1's ephemeral self-signed localhost cert. */
public final class CoreReadyProbe {

    public static final long READY_TIMEOUT_MS = 60000;
    private static final long RETRY_SLEEP_MS = 60;
    private static volatile SSLSocketFactory loopbackSocketFactory;

    private CoreReadyProbe() {
    }

    public static boolean probeOnce(Context context, int port) {
        HttpsURLConnection connection = null;
        try {
            if (context == null) {
                return false;
            }
            URL url = new URL(CoreUrl.startUrl(port));
            connection = (HttpsURLConnection) url.openConnection();
            connection.setSSLSocketFactory(getLoopbackSocketFactory());
            connection.setHostnameVerifier(new HostnameVerifier() {
                @Override
                public boolean verify(String hostname, SSLSession session) {
                    return "127.0.0.1".equals(hostname) || "localhost".equals(hostname);
                }
            });
            connection.setConnectTimeout(800);
            connection.setReadTimeout(800);
            connection.setUseCaches(false);
            connection.setInstanceFollowRedirects(false);
            connection.setRequestMethod("GET");
            connection.connect();

            int responseCode = connection.getResponseCode();
            return responseCode >= 100 && responseCode <= 599;
        } catch (Exception notReady) {
            ProcessUtils.sleep(RETRY_SLEEP_MS);
            return false;
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private static SSLSocketFactory getLoopbackSocketFactory() throws Exception {
        SSLSocketFactory sf = loopbackSocketFactory;
        if (sf != null) {
            return sf;
        }
        synchronized (CoreReadyProbe.class) {
            sf = loopbackSocketFactory;
            if (sf != null) {
                return sf;
            }
            TrustManager[] tm = new TrustManager[]{
                    new X509TrustManager() {
                        @Override
                        public void checkClientTrusted(X509Certificate[] chain, String authType) {
                        }

                        @Override
                        public void checkServerTrusted(X509Certificate[] chain, String authType) {
                        }

                        @Override
                        public X509Certificate[] getAcceptedIssuers() {
                            return new X509Certificate[0];
                        }
                    }
            };
            SSLContext sc = SSLContext.getInstance("TLS");
            sc.init(null, tm, new SecureRandom());
            sf = sc.getSocketFactory();
            loopbackSocketFactory = sf;
            return sf;
        }
    }
}
