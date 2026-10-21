# Spec Pits360 — Diseño y arquitectura

## 1. Token system

### Colores (60 semánticos)

| Regla | Ejemplo |
|---|---|
| Figma `color/bg/app` | → Android `@color/bg_app` |
| `/` → `_` | `color/status/info-bg` → `@color/status_info_bg` |
| `-` → `_` | `color/text/on-action` → `@color/text_on_action` |

**Modo claro**: 60 tokens en `res/values/colors.xml`
**Modo oscuro**: 22 tokens que cambian en `res/values-night/colors.xml` (38 fijos se heredan)

### TextAppearance (6 estilos)

| Figma | Android | Size | Weight |
|---|---|---|---|
| `Pits360/Display` | `TextAppearance.Pits360.Display` | 36sp | 800 |
| `Pits360/Title` | `TextAppearance.Pits360.Title` | 16sp | 700 |
| `Pits360/Title-Small` | `TextAppearance.Pits360.TitleSmall` | 14sp | 700 |
| `Pits360/Body` | `TextAppearance.Pits360.Body` | 14sp | 400 |
| `Pits360/Label` | `TextAppearance.Pits360.Label` | 12sp | 700 |
| `Pits360/Caption` | `TextAppearance.Pits360.Caption` | 10sp | 500 |

### Dimens (medidas fijas)

| Name | Value | Uso |
|---|---|---|
| `pits360_top_app_bar_height` | 48dp | TopAppBar |
| `pits360_bottom_nav_height` | 60dp | BottomNav |
| `pits360_bottom_nav_cell_height` | 58dp | Celda individual |
| `pits360_icon_12` … `pits360_icon_24` | 12-24dp | Slots de icono |
| `pits360_text_display` … `pits360_text_caption` | 10-36sp | Textos |

## 2. Navegación

### Estructura

```
MainActivity (single Activity)
  └─ NavHostFragment
       ├─ SplashFragment
       ├─ LoginFragment
       ├─ RegistroFragment
       └─ RoleFragment (container)
            ├─ BottomNav + NavHostFragment (cliente)
            ├─ BottomNav + NavHostFragment (técnico)
            └─ BottomNav + NavHostFragment (admin)
```

### BottomNav por rol

| Rol | Items | Labels |
|---|---|---|
| Cliente | 5 | Inicio, Garaje, Citas, Talleres, Perfil |
| Técnico | 3 | Ordenes, Taller, Perfil |
| Admin | 5 | Inicio, Solicitudes, Ordenes, Catalog., Config. |

### TopAppBar

- `pits360_top_app_bar.xml` reutilizable
- Variantes: Home (sin back), Pantalla (con back), Atras (412dp, solo A2)

## 3. Componentes

### Familias CSS → Android

| CSS | Android |
|---|---|
| `button.css` | `MaterialButton` + estilos |
| `badge.css` | `MaterialChip` o custom drawable |
| `chip.css` | `Chip` + `ChipGroup` |
| `input.css` | `TextInputLayout` + `TextInputEditText` |
| `card.css` | `MaterialCardView` |
| `list.css` | `RecyclerView` + `ListAdapter` |
| `nav.css` | `BottomNavigationView` |
| `topbar.css` | `MaterialToolbar` |

### Iconos

- 132 nombres de Material Symbols verbatim
- Implementación: `TextView` con `fontFamily` Material Symbols o `ImageVector`
- Slot sizes: 12, 14, 15, 16, 18, 20, 22, 24 dp

## 4. Datos

### Mock layer (Fase 1-5)

```java
public interface AuthRepository {
    LiveData<AuthResult> login(String email, String password);
    LiveData<AuthResult> register(User user);
}

public class FakeAuthRepository implements AuthRepository {
    // Handler.delay(1500) → success con datos hardcodeados
}
```

### DAO layer (Fase 6)

```java
@Entity
public class Vehiculo {
    @PrimaryKey
    public String id;
    public String placa;
    public String marca;
    public String modelo;
    public int anio;
    public int kilometraje;
    public String fotoUrl;
}
```

### REST layer (Fase 6)

```java
public interface Pits360Api {
    @POST("auth/login")
    Call<LoginResponse> login(@Body LoginRequest request);

    @GET("vehiculos")
    Call<List<Vehiculo>> getVehiculos(@Header("Authorization") String token);
}
```

## 5. Testing

- **Unit tests**: JUnit 4 para ViewModels y Repository
- **UI tests**: Instrumented tests con `connectedAndroidTest`
- **MCP mobile-next**: Pruebas en dispositivo físico/emulator
- **MCP Figma**: Validación visual contra blueprint

## 6. Entrega

- Release build sin minificación (`isMinifyEnabled = false`)
- Video demo ≤5 min (MP4)
- ZIP con proyecto + PDF integrantes
- Semana 17 (Campus)
