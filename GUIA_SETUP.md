# 🚛 Flotilla App - Guía Completa de Configuración

## 📋 Resumen del Proyecto

App Android para control de flotilla vehicular. Los conductores toman foto del odómetro
al finalizar su ruta diaria. Si no la envían antes de las 7:00 PM, reciben una notificación.

---

## 🔧 PASO 1: Abrir el Proyecto en Android Studio

1. Abre Android Studio
2. File → Open → Selecciona la carpeta `FlotillaApp`
3. Espera a que Gradle sincronice (puede tardar unos minutos la primera vez)
4. Si pide actualizar Gradle, acepta las sugerencias

---

## 🔥 PASO 2: Configurar Firebase (MUY IMPORTANTE)

### 2.1 Crear proyecto en Firebase
1. Ve a https://console.firebase.google.com
2. Click en "Agregar proyecto"
3. Nombre: **FlotillaApp** (o el que prefieras)
4. Desactiva Google Analytics (no lo necesitamos por ahora)
5. Click en "Crear proyecto"

### 2.2 Agregar app Android
1. En la consola de Firebase, click en el ícono de Android
2. Nombre del paquete: **com.flotilla.app**
3. Apodo: Flotilla App
4. SHA-1: (para obtenerlo, en Android Studio → Terminal → ejecuta):
   ```
   ./gradlew signingReport
   ```
   Copia el SHA-1 de debug
5. Click en "Registrar app"
6. **DESCARGA el archivo `google-services.json`**
7. Cópialo a: `FlotillaApp/app/google-services.json`

### 2.3 Activar Authentication
1. En Firebase Console → Authentication → Sign-in method
2. Habilita **"Correo electrónico/Contraseña"**
3. Guarda

### 2.4 Crear Firestore Database
1. Firebase Console → Firestore Database → Crear base de datos
2. Selecciona modo **"Producción"**
3. Ubicación: **us-central1** (o la más cercana a Guatemala)
4. Click en "Crear"

### 2.5 Reglas de Firestore
En Firestore → Reglas, pega esto:

```
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    
    // Conductores: solo lectura para usuarios autenticados
    match /drivers/{driverId} {
      allow read: if request.auth != null;
      allow write: if request.auth != null && 
        get(/databases/$(database)/documents/drivers/$(driverId)).data.role == 'admin';
    }
    
    // Vehículos: lectura para todos los autenticados, escritura solo admin
    match /vehicles/{vehicleId} {
      allow read: if request.auth != null;
      allow write: if request.auth != null;
    }
    
    // Registros de odómetro: cada conductor puede leer/escribir los suyos
    match /odometer_records/{recordId} {
      allow read: if request.auth != null;
      allow create: if request.auth != null;
      allow update, delete: if request.auth != null && 
        resource.data.driverId == request.auth.uid;
    }
  }
}
```

### 2.6 Activar Firebase Storage
1. Firebase Console → Storage → Comenzar
2. Reglas de Storage:

```
rules_version = '2';
service firebase.storage {
  match /b/{bucket}/o {
    match /odometer_photos/{allPaths=**} {
      allow read: if request.auth != null;
      allow write: if request.auth != null
        && request.resource.size < 10 * 1024 * 1024
        && request.resource.contentType.matches('image/.*');
    }
  }
}
```

---

## 👤 PASO 3: Crear Datos Iniciales

### 3.1 Crear usuario administrador (TÚ)
1. Firebase Console → Authentication → Agregar usuario
2. Email: tu-email@ejemplo.com
3. Contraseña: (tu contraseña segura)
4. Copia el **UID** que se genera

### 3.2 Crear tu documento de conductor/admin en Firestore
1. Firestore → Colección `drivers` → Agregar documento
2. ID del documento: (auto-generado está bien)
3. Campos:

| Campo                | Tipo   | Valor                        |
|----------------------|--------|------------------------------|
| uid                  | string | (el UID de Authentication)   |
| name                 | string | Tu Nombre Completo           |
| email                | string | tu-email@ejemplo.com         |
| phone                | string | +502 1234 5678               |
| role                 | string | admin                        |
| active               | boolean| true                         |
| biometricEnabled     | boolean| false                        |
| assignedVehicleId    | string | (vacío por ahora)            |
| assignedVehiclePlate | string | (vacío por ahora)            |

### 3.3 Crear conductores
Repite el proceso para cada conductor:
1. Authentication → Agregar usuario (email + contraseña temporal)
2. Firestore → `drivers` → Agregar documento con role: "driver"

### 3.4 Registrar vehículos en Firestore
1. Firestore → Colección `vehicles` → Agregar documento
2. Campos por cada vehículo:

| Campo                | Tipo    | Valor                    |
|----------------------|---------|--------------------------|
| plate                | string  | P-123ABC                 |
| brand                | string  | Toyota                   |
| model                | string  | Hilux                    |
| year                 | number  | 2020                     |
| type                 | string  | pickup                   |
| oilChangeIntervalKm  | number  | 5000                     |
| lastOilChangeKm      | number  | 130000                   |
| assignedDriverId     | string  | (ID doc del conductor)   |
| active               | boolean | true                     |

### 3.5 Asignar vehículo a conductor
En el documento del conductor en `drivers`, actualiza:
- `assignedVehicleId`: ID del documento del vehículo
- `assignedVehiclePlate`: placa del vehículo (ej: "P-123ABC")

---

## 📱 PASO 4: Compilar y Probar

1. Conecta un teléfono Android por USB (con Depuración USB activada)
   O usa un emulador de Android Studio
2. Click en ▶ Run
3. Inicia sesión con las credenciales que creaste
4. Prueba tomar una foto del tablero
5. Verifica en Firebase Console → Firestore que el registro aparece
6. Verifica en Storage que la foto se subió

---

## 📊 Estructura de Datos en Firestore

```
📁 drivers/
  └── {driverDocId}
      ├── uid: "firebase-auth-uid"
      ├── name: "Juan Pérez"
      ├── email: "juan@ejemplo.com"
      ├── phone: "+502 5555 1234"
      ├── role: "driver" | "admin"
      ├── assignedVehicleId: "vehicleDocId"
      ├── assignedVehiclePlate: "P-123ABC"
      ├── biometricEnabled: false
      └── active: true

📁 vehicles/
  └── {vehicleDocId}
      ├── plate: "P-123ABC"
      ├── brand: "Toyota"
      ├── model: "Hilux"
      ├── year: 2020
      ├── type: "pickup"
      ├── oilChangeIntervalKm: 5000
      ├── lastOilChangeKm: 130000
      ├── assignedDriverId: "driverDocId"
      └── active: true

📁 odometer_records/
  └── {recordId}
      ├── driverId: "driverDocId"
      ├── driverName: "Juan Pérez"
      ├── vehicleId: "vehicleDocId"
      ├── vehiclePlate: "P-123ABC"
      ├── photoUrl: "https://firebasestorage.../photo.jpg"
      ├── odometerKm: 135166
      ├── dailyKm: 120
      ├── fuelLevel: "3/4"
      ├── notes: "Todo bien"
      ├── latitude: 14.6349
      ├── longitude: -90.5069
      ├── timestamp: (Firestore Timestamp)
      └── date: "2026-04-14"
```

---

## 🔔 Sistema de Notificaciones

- **Alarma local**: Se programa a las 7:00 PM todos los días
- **Lógica**: A las 7 PM, verifica en Firestore si hay registro del día
- **Si NO hay registro**: muestra notificación push local
- **Persistencia**: Se re-programa al reiniciar el dispositivo (BootReceiver)

---

## 🔐 Flujo de Autenticación

1. **Primer ingreso**: Usuario + contraseña (Firebase Auth)
2. **Después del login**: Se pregunta si desea activar huella
3. **Ingresos posteriores**: Si activó huella → autenticación biométrica
4. **Si falla la huella**: Opción de usar contraseña
5. **Sesión**: Se mantiene activa hasta cerrar sesión manualmente

---

## 📐 Flujo de la App

```
[Splash] → ¿Sesión activa?
  ├── SÍ → ¿Huella activada?
  │       ├── SÍ → [Biometric Prompt] → [Dashboard]
  │       └── NO → [Dashboard]
  └── NO → [Login] → [Dashboard]

[Dashboard]
  ├── Ver estado de hoy (foto enviada o pendiente)
  ├── Ver último registro
  ├── [📸 Tomar foto] → [Cámara] → [Preview + Datos] → Subir → [Dashboard]
  └── Menú:
      ├── [Historial] → Lista de registros anteriores
      └── [Cerrar sesión] → [Login]
```

---

## 🚀 SIGUIENTE FASE: App de Escritorio (NetBeans)

Con estos datos en Firebase, la app de escritorio podrá:
1. Conectarse a Firestore para leer todos los registros
2. Generar reportes de km diarios por vehículo
3. Calcular cuándo toca cambio de aceite
4. Mostrar alertas de mantenimiento
5. Ver fotos del odómetro de cada conductor
6. Dashboard con estadísticas de toda la flotilla

Cuando estés listo para la Fase 2, me dices y comenzamos con NetBeans + Java + Firebase Admin SDK.

---

## ❓ Problemas Comunes

| Problema | Solución |
|----------|----------|
| "No se puede conectar a Firebase" | Verifica que `google-services.json` esté en `/app/` |
| "Error de autenticación" | Verifica que el email esté en Firebase Auth |
| "La foto no sube" | Verifica reglas de Storage y que tenga internet |
| "No llega la notificación" | Verifica permisos de notificación en ajustes del teléfono |
| "La huella no funciona" | Verifica que el teléfono tenga huella registrada en ajustes |
| Gradle sync fails | File → Invalidate Caches → Restart |
