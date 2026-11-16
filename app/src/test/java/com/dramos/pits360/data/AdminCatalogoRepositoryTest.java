package com.dramos.pits360.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import android.content.Context;
import android.os.Looper;

import androidx.room.Room;

import com.dramos.pits360.data.api.Pits360Api;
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
import com.dramos.pits360.data.db.AppDatabase;
import com.dramos.pits360.data.entity.CitaEntity;
import com.dramos.pits360.data.entity.HorarioEntity;
import com.dramos.pits360.data.entity.OrdenEntity;
import com.dramos.pits360.data.entity.ServicioEntity;
import com.dramos.pits360.data.entity.TallerEntity;
import com.dramos.pits360.data.entity.TecnicoEntity;
import com.dramos.pits360.data.entity.VehiculoEntity;
import com.dramos.pits360.model.User;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Executor;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import okio.Timeout;
import retrofit2.Call;
import retrofit2.Response;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, manifest = Config.NONE)
public class AdminCatalogoRepositoryTest {

    private AppDatabase db;
    private FakeApi api;
    private AdminCatalogoRepository repo;

    @Before
    public void setUp() {
        Context context = RuntimeEnvironment.getApplication();
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase.class)
                .allowMainThreadQueries()
                .build();
        api = new FakeApi();
        Executor directo = Runnable::run;
        repo = new AdminCatalogoRepositoryImpl(api, db, directo);
    }

    @After
    public void tearDown() {
        db.close();
    }

    @Test
    public void guardarHorarios_exitoso_escribeEnRoom() {
        api.horariosGuardados = Arrays.asList(horario("h1", 1), horario("h2", 2));

        repo.guardarHorarios("t1", Arrays.asList(payload(1), payload(2)), sinError());
        idleMain();

        List<HorarioEntity> guardados = db.horarioDao().getByTaller("t1");
        assertEquals(2, guardados.size());
        assertEquals("09:00", guardados.get(0).horaInicio);
    }

    @Test
    public void listarHorarios_conErrorHttp_noBorraLasFilasExistentes() {
        db.horarioDao().insertAll(Collections.singletonList(
                new HorarioEntity("h1", "t1", 1, "09:00", "18:00", true)));
        api.errorListarHorarios = true;
        final String[] error = new String[1];

        repo.listarHorarios("t1", new Callback<List<HorarioDto>>() {
            @Override
            public void onSuccess(List<HorarioDto> result) {
                fail("No deberia llegar al servidor");
            }

            @Override
            public void onError(String message) {
                error[0] = message;
            }
        });
        idleMain();

        assertNotNull(error[0]);
        assertEquals(1, db.horarioDao().getByTaller("t1").size());
    }

    @Test
    public void listarHorarios_exitoso_reemplazaSoloElTallerPedido() {
        db.horarioDao().insertAll(Arrays.asList(
                new HorarioEntity("viejo", "t1", 1, "08:00", "12:00", true),
                new HorarioEntity("otro", "t2", 1, "08:00", "12:00", true)));
        api.horariosListados = Collections.singletonList(horario("h1", 2));

        repo.listarHorarios("t1", sinError());
        idleMain();

        List<HorarioEntity> t1 = db.horarioDao().getByTaller("t1");
        assertEquals(1, t1.size());
        assertEquals("h1", t1.get(0).id);
        assertEquals("El reemplazo no toca otros talleres", 1,
                db.horarioDao().getByTaller("t2").size());
    }

    @Test
    public void crearTecnico_exitoso_escribeElTecnico() {
        api.tecnico = new TecnicoEntity("tec1", "Ana", "ana@pits360.com", "555", "t1");

        repo.crearTecnico(requestTecnico(), sinError());
        idleMain();

        List<TecnicoEntity> tecnicos = db.tecnicoDao().getAll();
        assertEquals(1, tecnicos.size());
        assertEquals("Ana", tecnicos.get(0).nombre);
        assertEquals("t1", tecnicos.get(0).tallerId);
    }

    @Test
    public void disponibilidad_noEscribeEnRoom() {
        api.slots = Arrays.asList(slot("09:00", true), slot("10:00", false));
        final List<SlotDto> recibidos = new ArrayList<>();

        repo.disponibilidad("t1", "2026-11-05", "s1", new Callback<List<SlotDto>>() {
            @Override
            public void onSuccess(List<SlotDto> result) {
                recibidos.addAll(result);
            }

            @Override
            public void onError(String message) {
                fail(message);
            }
        });
        idleMain();

        assertEquals(2, recibidos.size());
        assertFalse(recibidos.get(1).disponible);
        assertTrue(db.horarioDao().getByTaller("t1").isEmpty());
        assertTrue(db.tecnicoDao().getAll().isEmpty());
        assertTrue(db.tallerDao().getAll().isEmpty());
        assertTrue(db.servicioDao().getAll().isEmpty());
    }

    // Helpers ---------------------------------------------------------------

    private static void idleMain() {
        Shadows.shadowOf(Looper.getMainLooper()).idle();
    }

    private static <T> Callback<T> sinError() {
        return new Callback<T>() {
            @Override
            public void onSuccess(T result) {
            }

            @Override
            public void onError(String message) {
                fail(message);
            }
        };
    }

    private static HorarioDto horario(String id, int dia) {
        HorarioDto dto = new HorarioDto();
        dto.id = id;
        dto.tallerId = "t1";
        dto.diaSemana = dia;
        dto.horaInicio = "09:00";
        dto.horaFin = "18:00";
        dto.activo = true;
        return dto;
    }

    private static HorarioDto payload(int dia) {
        HorarioDto dto = new HorarioDto();
        dto.diaSemana = dia;
        dto.horaInicio = "09:00";
        dto.horaFin = "18:00";
        dto.activo = true;
        return dto;
    }

    private static SlotDto slot(String hora, boolean disponible) {
        SlotDto dto = new SlotDto();
        dto.hora = hora;
        dto.disponible = disponible;
        return dto;
    }

    private static TecnicoRequestDto requestTecnico() {
        TecnicoRequestDto dto = new TecnicoRequestDto();
        dto.nombre = "Ana";
        dto.email = "ana@pits360.com";
        dto.password = "secreta";
        dto.telefono = "555";
        dto.tallerId = "t1";
        return dto;
    }

    private static <T> Llamada<ApiResponse<T>> respuesta(T data) {
        ApiResponse<T> envelope = new ApiResponse<>();
        envelope.data = data;
        envelope.message = "ok";
        return new Llamada<>(Response.success(envelope));
    }

    private static <T> Llamada<ApiResponse<T>> errorHttp() {
        ResponseBody body = ResponseBody.create("{}", MediaType.parse("application/json"));
        return new Llamada<>(Response.error(500, body));
    }

    /** Call sincrona: los tests no necesitan MockWebServer. */
    private static class Llamada<T> implements Call<T> {

        private final Response<T> response;

        Llamada(Response<T> response) {
            this.response = response;
        }

        @Override
        public Response<T> execute() {
            return response;
        }

        @Override
        public void enqueue(retrofit2.Callback<T> callback) {
            callback.onResponse(this, response);
        }

        @Override
        public boolean isExecuted() {
            return true;
        }

        @Override
        public void cancel() {
        }

        @Override
        public boolean isCanceled() {
            return false;
        }

        @Override
        public Call<T> clone() {
            return new Llamada<>(response);
        }

        @Override
        public okhttp3.Request request() {
            return null;
        }

        @Override
        public Timeout timeout() {
            return null;
        }
    }

    /** Implementacion manual: solo responden las llamadas que usa el test. */
    private static class FakeApi implements Pits360Api {

        List<HorarioDto> horariosGuardados = new ArrayList<>();
        List<HorarioDto> horariosListados = new ArrayList<>();
        List<SlotDto> slots = new ArrayList<>();
        TecnicoEntity tecnico;
        boolean errorListarHorarios;

        @Override
        public Call<ApiResponse<List<HorarioDto>>> getHorarios(String tallerId) {
            return errorListarHorarios ? errorHttp() : respuesta(horariosListados);
        }

        @Override
        public Call<ApiResponse<List<HorarioDto>>> guardarHorarios(String tallerId,
                                                                   List<HorarioDto> horarios) {
            return respuesta(horariosGuardados);
        }

        @Override
        public Call<ApiResponse<TecnicoEntity>> crearTecnico(TecnicoRequestDto request) {
            return respuesta(tecnico);
        }

        @Override
        public Call<ApiResponse<List<TecnicoEntity>>> getTecnicos(String rol, String tallerId) {
            return respuesta(new ArrayList<>());
        }

        @Override
        public Call<ApiResponse<List<SlotDto>>> getDisponibilidad(String tallerId, String fecha,
                                                                  String servicioId) {
            return respuesta(slots);
        }

        // No usados por estos tests -----------------------------------------

        @Override
        public Call<ApiResponse<LoginResponse>> login(LoginRequest request) {
            return null;
        }

        @Override
        public Call<ApiResponse<LoginResponse>> register(RegisterRequest request) {
            return null;
        }

        @Override
        public Call<ApiResponse<ForgotPasswordResponseDto>> forgotPassword(
                ForgotPasswordRequestDto request) {
            return null;
        }

        @Override
        public Call<ApiResponse<LoginResponse>> getMe() {
            return null;
        }

        @Override
        public Call<ApiResponse<List<User>>> getUsuarios(String rol) {
            return null;
        }

        @Override
        public Call<ApiResponse<User>> getUsuario(String id) {
            return null;
        }

        @Override
        public Call<ApiResponse<UsuarioPublicoDto>> getUsuarioPublico(String id) {
            return null;
        }

        @Override
        public Call<PerfilResponse> actualizarPerfil(PerfilRequest request) {
            return null;
        }

        @Override
        public Call<ApiResponse<VehiculoEntity>> crearVehiculo(VehiculoEntity request) {
            return null;
        }

        @Override
        public Call<ApiResponse<List<VehiculoEntity>>> getVehiculos() {
            return null;
        }

        @Override
        public Call<ApiResponse<VehiculoEntity>> actualizarVehiculo(String id,
                                                                    VehiculoEntity request) {
            return null;
        }

        @Override
        public Call<ApiResponse<Boolean>> eliminarVehiculo(String id) {
            return null;
        }

        @Override
        public Call<ApiResponse<AdjuntoDto>> subirAdjunto(MultipartBody.Part file,
                                                          RequestBody categoria,
                                                          RequestBody vehiculoId,
                                                          RequestBody ordenId,
                                                          RequestBody descripcion) {
            return null;
        }

        @Override
        public Call<ApiResponse<List<AdjuntoDto>>> getAdjuntosVehiculo(String vehiculoId) {
            return null;
        }

        @Override
        public Call<ApiResponse<List<OrdenAdjuntoDto>>> getAdjuntosOrden(String ordenId) {
            return null;
        }

        @Override
        public Call<ApiResponse<EliminadoDto>> eliminarAdjunto(String adjuntoId) {
            return null;
        }

        @Override
        public Call<ApiResponse<List<OrdenEntity>>> getOrdenes() {
            return null;
        }

        @Override
        public Call<ApiResponse<List<OrdenEntity>>> getOrdenesByVehiculo(String vehiculoId) {
            return null;
        }

        @Override
        public Call<ApiResponse<List<OrdenEntity>>> getOrdenesByTecnico(String tecnicoId) {
            return null;
        }

        @Override
        public Call<ApiResponse<List<CitaEntity>>> getCitas(String estado) {
            return null;
        }

        @Override
        public Call<ApiResponse<CitaEntity>> crearCita(CitaEntity request) {
            return null;
        }

        @Override
        public Call<ApiResponse<CitaEntity>> aprobarCita(String id) {
            return null;
        }

        @Override
        public Call<ApiResponse<CitaEntity>> rechazarCita(String id) {
            return null;
        }

        @Override
        public Call<ApiResponse<OrdenEntity>> convertirCita(String id,
                                                            AsignarTecnicoRequestDto request) {
            return null;
        }

        @Override
        public Call<ApiResponse<OrdenEntity>> asignarTecnico(String id,
                                                             AsignarTecnicoRequestDto request) {
            return null;
        }

        @Override
        public Call<ApiResponse<OrdenEntity>> avanzarOrden(String id, AvanceRequestDto request) {
            return null;
        }

        @Override
        public Call<ApiResponse<OrdenEntity>> agregarNota(String id, NotaRequestDto request) {
            return null;
        }

        @Override
        public Call<ApiResponse<OrdenEntity>> registrarPago(String id, PagoRequestDto request) {
            return null;
        }

        @Override
        public Call<ApiResponse<OrdenEntity>> cerrarOrden(String id) {
            return null;
        }

        @Override
        public Call<ApiResponse<OrdenEntity>> cancelarOrden(String id, CancelarRequestDto request) {
            return null;
        }

        @Override
        public Call<ApiResponse<List<OrdenEventoDto>>> getOrdenEventos(String ordenId) {
            return null;
        }

        @Override
        public Call<ApiResponse<List<TallerEntity>>> getTalleres() {
            return null;
        }

        @Override
        public Call<ApiResponse<List<ServicioEntity>>> getServicios() {
            return null;
        }

        @Override
        public Call<ApiResponse<TallerEntity>> crearTaller(TallerEntity request) {
            return null;
        }

        @Override
        public Call<ApiResponse<TallerEntity>> actualizarTaller(String id, TallerEntity request) {
            return null;
        }

        @Override
        public Call<ApiResponse<Boolean>> eliminarTaller(String id) {
            return null;
        }

        @Override
        public Call<ApiResponse<TallerEntity>> subirFotoTaller(String id, MultipartBody.Part file) {
            return null;
        }

        @Override
        public Call<ApiResponse<ServicioEntity>> crearServicio(ServicioEntity request) {
            return null;
        }

        @Override
        public Call<ApiResponse<ServicioEntity>> actualizarServicio(String id,
                                                                   ServicioEntity request) {
            return null;
        }

        @Override
        public Call<ApiResponse<Boolean>> eliminarServicio(String id) {
            return null;
        }

        @Override
        public Call<ApiResponse<ServicioEntity>> subirFotoServicio(String id,
                                                                   MultipartBody.Part file) {
            return null;
        }

        @Override
        public Call<ApiResponse<TecnicoEntity>> actualizarTecnico(String id,
                                                                  TecnicoRequestDto request) {
            return null;
        }
    }
}
