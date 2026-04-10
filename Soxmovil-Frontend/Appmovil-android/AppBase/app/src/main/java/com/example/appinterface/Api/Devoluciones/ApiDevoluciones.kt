package com.example.appinterface.Api.Devoluciones

import com.example.appinterface.Modelos.Devoluciones.Devoluciones
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Call
import retrofit2.http.*

interface ApiDevoluciones {

    @GET("devoluciones")
    fun getDevoluciones(): Call<List<Devoluciones>>

    @GET("devoluciones/{id}")
    fun getDevolucion(@Path("id") id: Int): Call<Devoluciones>

    @Multipart
    @POST("devoluciones")
    fun createDevolucion(
        @Part("numero_remesa")         numeroRemesa:  RequestBody,
        @Part("despachos_id")       despachosId:      RequestBody,
        @Part("usuarios_id")        usuariosId:       RequestBody,
        @Part("fecha_devolucion")   fechaDevolucion:  RequestBody,
        @Part("motivo_devolucion")  motivoDevolucion: RequestBody,
        @Part("estado_devolucion")  estadoDevolucion: RequestBody,
        @Part("observaciones")      observaciones:    RequestBody,
        @Part foto:                                   MultipartBody.Part?
    ): Call<ResponseBody>

    @PUT("devoluciones/{id}")
    fun updateDevolucion(@Path("id") id: Int, @Body devolucion: Devoluciones): Call<ResponseBody>

    @DELETE("devoluciones/{id}")
    fun deleteDevolucion(@Path("id") id: Int): Call<ResponseBody>
}