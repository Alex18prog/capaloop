# CapaLoop

🇬🇧 [English](README.md) · 🇪🇸 Español

**Un flujo real de ISO 9001 — No Conformidades y CAPA (Acciones Correctivas/Preventivas) con transiciones de estado por rol y un rastro de auditoría inmutable. No es un CRUD con un login pegado encima.**

![Java](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3-6DB33F?logo=springboot&logoColor=white)
![Spring Security](https://img.shields.io/badge/Spring%20Security-JWT-6DB33F?logo=springsecurity&logoColor=white)
![Angular](https://img.shields.io/badge/Frontend-Angular-DD0031?logo=angular&logoColor=white)
![Maven](https://img.shields.io/badge/build-Maven-C71A36?logo=apachemaven&logoColor=white)
![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)

![Demo de CapaLoop](screenshots/capaloop-demo.gif)

Este es el backend. El frontend en Angular vive en un repo hermano: [capaloop-frontend](https://github.com/Alex18prog/capaloop-frontend).

## Qué es esto

CapaLoop gestiona el flujo real de gestión de calidad de ISO 9001: alguien reporta una No Conformidad (algo salió mal en planta), un Responsable de Calidad la revisa y aprueba, se crea una CAPA (Acción Correctiva/Preventiva) que recorre su propio ciclo de vida — en progreso, pendiente de verificación, verificada por un auditor — y solo entonces la No Conformidad original se cierra, automáticamente, en cuanto todas sus CAPA vinculadas quedan realmente resueltas. Cada transición está controlada por rol y queda registrada de forma inmutable.

## Por qué este proyecto

- **Dos flujos de trabajo separados, no un único enum compartido.** Una No Conformidad y su CAPA tienen ciclos de vida genuinamente distintos en la práctica real de ISO 9001 — la NC se revisa y aprueba *antes* de que exista siquiera la CAPA que la resuelve. Modelarlas como una única máquina de estados compartida habría sido más fácil y habría estado mal.
- **Segregación de funciones forzada por el sistema de tipos, no por convención.** Cada transición recibe un único `Role`, nunca un conjunto — mezclar roles implícitamente no es algo que el código permita hacer por accidente. Y la auto-aprobación se bloquea explícitamente: quien creó o envió un registro no puede ser quien lo aprueba, aunque tenga el rol correcto.
- **Defensa en profundidad, deliberada.** Cada comprobación de rol existe en dos capas: Spring Security (`@PreAuthorize`) rechaza el rol incorrecto antes de que la petición llegue siquiera a la lógica de negocio, y las clases de workflow vuelven a comprobarlo de forma independiente. Si la superficie de la API cambia algún día, la regla de negocio sigue protegida desde dentro.
- **Un rastro de auditoría inmutable que la automatización también respeta.** Cuando una No Conformidad se cierra sola porque su última CAPA vinculada se verificó, ese cierre pasa por el mismo código de la máquina de estados que una transición manual — con un actor de sistema — así que queda registrado exactamente igual que cualquier cosa que hiciera una persona. Ninguna transición se salta el registro de auditoría, automática o no.

## La regla de auto-aprobación pilló dos fallos reales — dos veces, sin buscarlo

La regla de segregación de funciones (decisión de diseño de la Fase 1) no solo se probó de forma aislada — saltó de verdad, dos veces, contra personas que se habían olvidado de que existía:

Un guion de pruebas automatizado con Playwright hizo que `qm1` creara una CAPA y más tarde intentara aprobarla — y fue rechazado con un 400 y `SelfApprovalNotAllowedException`, aunque `qm1` tenía exactamente el rol correcto. Quien escribió el guion simplemente se había olvidado de la regla al componer el escenario. En vez de tratarlo como un fallo del guion a esquivar, se convirtió en un paso explícito del test: `qm1` queda bloqueado, un Responsable de Calidad *distinto* aprueba de verdad.

Volvió a pasar, de forma independiente, mientras se grababa el GIF de demostración de este README — el mismo fallo, el mismo bloqueo, el mismo mensaje llegando hasta la interfaz. Dos personas distintas, dos sesiones distintas, la misma regla atrapando el mismo despiste honesto las dos veces. Es un argumento mejor a favor de que la regla exista que cualquier test unitario por sí solo.

## Arquitectura

| Capa | Responsabilidad |
|---|---|
| `domain/` | Clases/records de Java planos — `NonConformance`, `Capa`, `AuditEntry`, sin anotaciones de framework |
| `workflow/` | `NonConformanceWorkflow` y `CapaWorkflow` — las máquinas de estados, con tablas explícitas de roles y comprobaciones de segregación de funciones, testables sin contexto de Spring |
| Entidades JPA | Las clases de dominio hechas persistentes, mantenidas separadas de la lógica de workflow que las gobierna |
| Spring Security | Autenticación JWT sin estado, comprobaciones de rol `@PreAuthorize` en cada endpoint de transición |
| API REST | CRUD más endpoints explícitos de transición que delegan en las clases de workflow, y un endpoint de historial de auditoría que el frontend renderiza como línea de tiempo |

## Ponerlo en marcha en local

```bash
mvn spring-boot:run
```

Arranca en `http://localhost:8080`. Usuarios de desarrollo (contraseña `password123` para todos): `reporter1`, `deptowner1`, `qm1`, `qm2`, `auditor1`.

```bash
# POST /api/auth/login con {"username": "qm1", "password": "password123"}
# devuelve un JWT — mándalo como "Authorization: Bearer <token>" en las siguientes peticiones
```

### Ejecutar los tests

```bash
mvn test
```

48 tests que cubren las máquinas de estados de forma aislada, la persistencia JPA, y tests de integración completos con simulación de rol real (`@WithMockUser`) que confirman que tanto la capa de Spring Security como la capa de workflow rechazan de forma independiente lo que deben rechazar.

## Limitaciones conocidas

- **H2 para desarrollo, todavía sin conectar a una base de datos de producción.** El driver de PostgreSQL está en el classpath, pero no hay ningún despliegue de producción configurado — mismo aviso en el README del frontend.
- **Sin rotación de refresh-token.** Los JWT son de corta duración y se reemiten con un nuevo login; no hay un flujo de renovación silenciosa, que una app de producción real querría tener.
- **Todavía sin despliegue público en vivo.** Backend más un frontend en Angular separado son dos servicios que alojar — el GIF de demo y la suite de tests son la prueba por ahora; un despliegue de un único servicio combinado (Spring Boot sirviendo directamente la app de Angular ya compilada) es el camino más probable si esto cambia.

## Roadmap

- [ ] Servir la app de Angular compilada desde Spring Boot como un único desplegable, y desplegarlo
- [ ] Flujo de refresh-token en vez de volver a hacer login cuando expira el JWT
- [ ] Adjuntar archivos como evidencia en las CAPA (fotos, documentos)

## Licencia

MIT — haz lo que quieras con esto, es un proyecto de portfolio.
