## Estructura de carpetas

src/main/java/com/doc/document_translate/
│
├── config/                 # Configuraciones (Beans, seguridad, Swagger, etc.)
│
├── domain/                 # 🟢 Núcleo del negocio (independiente de frameworks)
│   ├── model/              # Entidades del dominio (NO JPA)
│   ├── repository/         # Interfaces de repositorio (puertos)
│   └── service/            # Interfaces de servicios (casos de uso)
│
├── application/            # 🟡 Casos de uso (lógica de negocio)
│   ├── service/            # Implementación de servicios del dominio
│   └── dto/                # DTOs de entrada/salida
│
├── infrastructure/         # 🔵 Implementaciones técnicas
│   ├── persistence/        # Base de datos
│   │   ├── entity/         # Entidades JPA
│   │   ├── repository/     # Interfaces Spring Data JPA
│   │   └── adapter/        # Implementación de domain.repository
│   │
│   ├── external/           # APIs externas
│   └── config/             # Configuración técnica (DB, clients, etc.)
│
├── presentation/           # 🔴 Capa de entrada (web)
│   ├── controller/         # REST Controllers
│   └── exception/          # Manejo global de errores
│
└── DocumentTranslateApplication.java   # Clase main