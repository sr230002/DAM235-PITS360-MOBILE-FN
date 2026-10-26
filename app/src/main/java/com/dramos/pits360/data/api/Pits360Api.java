package com.dramos.pits360.data.api;

import com.dramos.pits360.data.api.dto.AdjuntoDto;
import com.dramos.pits360.data.api.dto.ApiResponse;
import com.dramos.pits360.data.api.dto.AsignarTecnicoRequestDto;
import com.dramos.pits360.data.api.dto.AvanceRequestDto;
import com.dramos.pits360.data.api.dto.CancelarRequestDto;
import com.dramos.pits360.data.api.dto.EliminadoDto;
import com.dramos.pits360.data.api.dto.ForgotPasswordRequestDto;
import com.dramos.pits360.data.api.dto.ForgotPasswordResponseDto;
import com.dramos.pits360.data.api.dto.HorarioDto;
import com.dramos.pits360.data.api.dto.LoginRequest;
import com.dramos.pits360.data.api.dto.LoginResponse;
import com.dramos.pits360.data.api.dto.NotaRequestDto;
import com.dramos.pits360.data.api.dto.OrdenAdjuntoDto;
import com.dramos.pits360.data.api.dto.OrdenEventoDto;
import com.dramos.pits360.data.api.dto.PagoRequestDto;
import com.dramos.pits360.data.api.dto.PerfilRequest;
import com.dramos.pits360.data.api.dto.PerfilResponse;
import com.dramos.pits360.data.api.dto.RegisterRequest;
import com.dramos.pits360.data.api.dto.SlotDto;
import com.dramos.pits360.data.api.dto.TecnicoRequestDto;
import com.dramos.pits360.data.api.dto.UsuarioPublicoDto;
import com.dramos.pits360.data.entity.CitaEntity;
import com.dramos.pits360.data.entity.OrdenEntity;
import com.dramos.pits360.data.entity.ServicioEntity;
import com.dramos.pits360.data.entity.TallerEntity;
import com.dramos.pits360.data.entity.TecnicoEntity;
import com.dramos.pits360.data.entity.VehiculoEntity;
import com.dramos.pits360.model.User;

import java.util.List;

import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Multipart;
import retrofit2.http.Part;
import retrofit2.http.Path;
import retrofit2.http.PUT;
import retrofit2.http.Query;

public interface Pits360Api {

    @POST("auth/login")
    Call<ApiResponse<LoginResponse>> login(@Body LoginRequest request);

    @POST("auth/register")
    Call<ApiResponse<LoginResponse>> register(@Body RegisterRequest request);

    @POST("auth/forgot-password")
    Call<ApiResponse<ForgotPasswordResponseDto>> forgotPassword(@Body ForgotPasswordRequestDto request);

    @GET("auth/me")
    Call<ApiResponse<LoginResponse>> getMe();

    @GET("usuarios")
    Call<ApiResponse<List<User>>> getUsuarios(@Query("rol") String rol);

    @GET("usuarios/{id}")
    Call<ApiResponse<User>> getUsuario(@Path("id") String id);

    // Perfil publico: lo puede leer cualquier rol autenticado.
    @GET("usuarios/{id}/publico")
    Call<ApiResponse<UsuarioPublicoDto>> getUsuarioPublico(@Path("id") String id);

    // El token (si cambia el correo) llega en la raiz de la respuesta, no dentro de data.
    @PUT("perfil")
    Call<PerfilResponse> actualizarPerfil(@Body PerfilRequest request);

    @POST("vehiculos")
    Call<ApiResponse<VehiculoEntity>> crearVehiculo(@Body VehiculoEntity request);

    @GET("vehiculos")
    Call<ApiResponse<List<VehiculoEntity>>> getVehiculos();

    @PUT("vehiculos/{id}")
    Call<ApiResponse<VehiculoEntity>> actualizarVehiculo(@Path("id") String id, @Body VehiculoEntity request);

    @DELETE("vehiculos/{id}")
    Call<ApiResponse<Boolean>> eliminarVehiculo(@Path("id") String id);

    // Adjuntos: multipart contra la API (nunca directo a Cloudinary).
    // usuarioId NO se manda: el servidor lo deduce del JWT.
    @Multipart
    @POST("adjuntos")
    Call<ApiResponse<AdjuntoDto>> subirAdjunto(
            @Part MultipartBody.Part file,
            @Part("categoria") RequestBody categoria,
            @Part("vehiculoId") RequestBody vehiculoId,
            @Part("ordenId") RequestBody ordenId,
            @Part("descripcion") RequestBody descripcion);

    @GET("adjuntos/vehiculo/{vehiculoId}")
    Call<ApiResponse<List<AdjuntoDto>>> getAdjuntosVehiculo(@Path("vehiculoId") String vehiculoId);

    @GET("adjuntos/orden/{ordenId}")
    Call<ApiResponse<List<OrdenAdjuntoDto>>> getAdjuntosOrden(@Path("ordenId") String ordenId);

    @DELETE("adjuntos/{adjuntoId}")
    Call<ApiResponse<EliminadoDto>> eliminarAdjunto(@Path("adjuntoId") String adjuntoId);

    @GET("ordenes")
    Call<ApiResponse<List<OrdenEntity>>> getOrdenes();

    @GET("ordenes/vehiculo/{vehiculoId}")
    Call<ApiResponse<List<OrdenEntity>>> getOrdenesByVehiculo(@Path("vehiculoId") String vehiculoId);

    @GET("ordenes/tecnico/{tecnicoId}")
    Call<ApiResponse<List<OrdenEntity>>> getOrdenesByTecnico(@Path("tecnicoId") String tecnicoId);

    // Workflow de la orden. Usuario y fecha los pone el servidor desde el JWT.
    @POST("ordenes/{id}/asignar-tecnico")
    Call<ApiResponse<OrdenEntity>> asignarTecnico(@Path("id") String id,
                                                  @Body AsignarTecnicoRequestDto request);

    @POST("ordenes/{id}/avance")
    Call<ApiResponse<OrdenEntity>> avanzarOrden(@Path("id") String id,
                                                @Body AvanceRequestDto request);

    @POST("ordenes/{id}/nota")
    Call<ApiResponse<OrdenEntity>> agregarNota(@Path("id") String id,
                                               @Body NotaRequestDto request);

    @POST("ordenes/{id}/pago")
    Call<ApiResponse<OrdenEntity>> registrarPago(@Path("id") String id,
                                                 @Body PagoRequestDto request);

    @POST("ordenes/{id}/cerrar")
    Call<ApiResponse<OrdenEntity>> cerrarOrden(@Path("id") String id);

    @POST("ordenes/{id}/cancelar")
    Call<ApiResponse<OrdenEntity>> cancelarOrden(@Path("id") String id,
                                                 @Body CancelarRequestDto request);

    @GET("ordenes/{id}/eventos")
    Call<ApiResponse<List<OrdenEventoDto>>> getOrdenEventos(@Path("id") String ordenId);

    @GET("citas")
    Call<ApiResponse<List<CitaEntity>>> getCitas(@Query("estado") String estado);

    @POST("citas")
    Call<ApiResponse<CitaEntity>> crearCita(@Body CitaEntity request);

    @POST("citas/{id}/aprobar")
    Call<ApiResponse<CitaEntity>> aprobarCita(@Path("id") String id);

    @POST("citas/{id}/rechazar")
    Call<ApiResponse<CitaEntity>> rechazarCita(@Path("id") String id);

    @POST("citas/{id}/convertir")
    Call<ApiResponse<OrdenEntity>> convertirCita(@Path("id") String id,
                                                 @Body AsignarTecnicoRequestDto request);

    @GET("talleres")
    Call<ApiResponse<List<TallerEntity>>> getTalleres();

    @GET("servicios")
    Call<ApiResponse<List<ServicioEntity>>> getServicios();

    // Catalogo admin: talleres, servicios, tecnicos y horarios.
    @POST("talleres")
    Call<ApiResponse<TallerEntity>> crearTaller(@Body TallerEntity request);

    @PUT("talleres/{id}")
    Call<ApiResponse<TallerEntity>> actualizarTaller(@Path("id") String id, @Body TallerEntity request);

    @DELETE("talleres/{id}")
    Call<ApiResponse<Boolean>> eliminarTaller(@Path("id") String id);

    @Multipart
    @POST("talleres/{id}/foto")
    Call<ApiResponse<TallerEntity>> subirFotoTaller(@Path("id") String id,
                                                    @Part MultipartBody.Part file);

    @POST("servicios")
    Call<ApiResponse<ServicioEntity>> crearServicio(@Body ServicioEntity request);

    @PUT("servicios/{id}")
    Call<ApiResponse<ServicioEntity>> actualizarServicio(@Path("id") String id,
                                                         @Body ServicioEntity request);

    @DELETE("servicios/{id}")
    Call<ApiResponse<Boolean>> eliminarServicio(@Path("id") String id);

    @Multipart
    @POST("servicios/{id}/foto")
    Call<ApiResponse<ServicioEntity>> subirFotoServicio(@Path("id") String id,
                                                        @Part MultipartBody.Part file);

    @POST("usuarios/tecnicos")
    Call<ApiResponse<TecnicoEntity>> crearTecnico(@Body TecnicoRequestDto request);

    @PUT("usuarios/{id}")
    Call<ApiResponse<TecnicoEntity>> actualizarTecnico(@Path("id") String id,
                                                       @Body TecnicoRequestDto request);

    @GET("usuarios")
    Call<ApiResponse<List<TecnicoEntity>>> getTecnicos(@Query("rol") String rol,
                                                       @Query("tallerId") String tallerId);

    @GET("talleres/{id}/horarios")
    Call<ApiResponse<List<HorarioDto>>> getHorarios(@Path("id") String tallerId);

    @PUT("talleres/{id}/horarios")
    Call<ApiResponse<List<HorarioDto>>> guardarHorarios(@Path("id") String tallerId,
                                                        @Body List<HorarioDto> horarios);

    @GET("talleres/{id}/disponibilidad")
    Call<ApiResponse<List<SlotDto>>> getDisponibilidad(@Path("id") String tallerId,
                                                       @Query("fecha") String fecha,
                                                       @Query("servicioId") String servicioId);
}
