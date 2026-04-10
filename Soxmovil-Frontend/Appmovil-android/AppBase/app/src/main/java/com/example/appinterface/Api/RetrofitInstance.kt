package com.example.appinterface.Api

import com.example.appinterface.Api.Auth.ApiAuth
import com.example.appinterface.Api.Despachos.ApiDespachos
import com.example.appinterface.Api.Devoluciones.ApiDevoluciones
import com.example.appinterface.Api.Entregas.ApiEntregas
import com.example.appinterface.Api.Mercancias.ApiMercancias
import com.example.appinterface.Api.Proveedores.ApiProveedores
import com.example.appinterface.Api.Seguimientos.ApiSeguimientos
import com.example.appinterface.Api.TipoPago.ApiTipoPago
import com.example.appinterface.Api.Usuario.ApiUsuarios
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitInstance {

    private const val BASE_URL_APIKOTLIN = "http://192.168.2.54:8080/"

    // Token se setea después del login
    var token: String = ""


    private val authenticatedClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .apply {
                        if (token.isNotEmpty()) {
                            addHeader("Authorization", "Bearer $token")
                        }
                    }
                    .build()
                chain.proceed(request)
            }
            .build()
    }


    private fun buildPublicRetrofit(): Retrofit {
        return Retrofit.Builder()
            .baseUrl(BASE_URL_APIKOTLIN)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    private fun buildAuthRetrofit(): Retrofit {
        return Retrofit.Builder()
            .baseUrl(BASE_URL_APIKOTLIN)
            .client(authenticatedClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    val apiAuth: ApiAuth by lazy {
        buildPublicRetrofit().create(ApiAuth::class.java)
    }

    // Autenticados — llevan el token automáticamente
    val apiUsuarios: ApiUsuarios by lazy {
        buildAuthRetrofit().create(ApiUsuarios::class.java)
    }
    val apiProveedores: ApiProveedores by lazy {
        buildAuthRetrofit().create(ApiProveedores::class.java)
    }
    val apiMercancias: ApiMercancias by lazy {
        buildAuthRetrofit().create(ApiMercancias::class.java)
    }
    val apiDespachos: ApiDespachos by lazy {
        buildAuthRetrofit().create(ApiDespachos::class.java)
    }
    val apiEntregas: ApiEntregas by lazy {
        buildAuthRetrofit().create(ApiEntregas::class.java)
    }
    val apiDevoluciones: ApiDevoluciones by lazy {
        buildAuthRetrofit().create(ApiDevoluciones::class.java)
    }
    val apiSeguimientos: ApiSeguimientos by lazy {
        buildAuthRetrofit().create(ApiSeguimientos::class.java)
    }
    val apiTipoPago: ApiTipoPago by lazy {
        buildAuthRetrofit().create(ApiTipoPago::class.java)
    }
}
