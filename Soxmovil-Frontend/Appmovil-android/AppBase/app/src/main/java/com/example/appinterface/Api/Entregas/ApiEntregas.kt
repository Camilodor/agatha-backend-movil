package com.example.appinterface.Api.Entregas


import com.example.appinterface.Modelos.Entregas.Entregas
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Call
import retrofit2.http.*

interface ApiEntregas {
    @GET("entregas")
    fun getEntregas(): Call<List<Entregas>>

    @GET("entregas/{id}")
    fun getEntrega(@Path("id") id: Int): Call<Entregas>
    @Multipart
    @POST("entregas")
    fun createEntrega(
        @Part("numero_remesa")         numeroRemesa:  RequestBody,
        @Part("despachos_id")          despachosId:     RequestBody,
        @Part("usuarios_id")           usuariosId:      RequestBody,
        @Part("nombre_recibe")         nombreRecibe:    RequestBody,
        @Part("numero_celular_recibe") numeroCelular:   RequestBody,
        @Part("fecha_entrega")         fechaEntrega:    RequestBody,
        @Part("estado_entrega")        estadoEntrega:   RequestBody,
        @Part("observaciones")         observaciones:   RequestBody,
        @Part foto:                                     MultipartBody.Part?
    ): Call<ResponseBody>

    @PUT("entregas/{id}")
    fun updateEntrega(@Path("id") id: Int, @Body entrega: Entregas): Call<ResponseBody>

    @DELETE("entregas/{id}")
    fun deleteEntrega(@Path("id") id: Int): Call<ResponseBody>
}
