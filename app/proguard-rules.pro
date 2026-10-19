# Reglas de ProGuard/R8 para la app de Sol García Estilista.
# De momento no se activa el minificado, así que este archivo es solo preventivo.

# Room
-keep class androidx.room.** { *; }

# Entidades y modelos serializados por Room
-keep class com.solgarcia.estilista.data.local.entity.** { *; }
