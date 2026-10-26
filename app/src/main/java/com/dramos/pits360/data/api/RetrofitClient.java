package com.dramos.pits360.data.api;

import android.content.Context;
import android.os.Build;

import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class RetrofitClient {

    // Emulador: loopback del host. Físico: IP LAN del PC que corre la API.
    private static final String EMULATOR_BASE_URL = "http://10.0.2.2:8080/api/";
    // shortcut: IP LAN fija (192.168.0.100); cambiar si el PC cambia de red o de IP.
    private static final String DEVICE_BASE_URL = "http://pits360.us-east-1.elasticbeanstalk.com/api/";

    private static String resolveBaseUrl() {
        boolean emulator = Build.FINGERPRINT.contains("generic") || Build.MODEL.contains("sdk");
        return emulator ? EMULATOR_BASE_URL : DEVICE_BASE_URL;
    }

    private static volatile RetrofitClient instance;

    private final Pits360Api api;
    private final TokenStore tokenStore;

    private RetrofitClient(Context context) {
        this.tokenStore = new TokenStore(context);

        HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
        // BASIC: no registrar cuerpos con contraseñas ni tokens.
        logging.setLevel(HttpLoggingInterceptor.Level.BASIC);

        OkHttpClient client = new OkHttpClient.Builder()
                .addInterceptor(new AuthInterceptor(tokenStore))
                .addInterceptor(logging)
                .build();

        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(resolveBaseUrl())
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build();

        this.api = retrofit.create(Pits360Api.class);
    }

    public static RetrofitClient getInstance(Context context) {
        if (instance == null) {
            synchronized (RetrofitClient.class) {
                if (instance == null) {
                    instance = new RetrofitClient(context);
                }
            }
        }
        return instance;
    }

    public Pits360Api getApi() {
        return api;
    }

    public TokenStore getTokenStore() {
        return tokenStore;
    }
}
