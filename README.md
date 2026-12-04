# Hazanex HUD 1.4.0 (Fabric, Minecraft 1.21.1)

HUD personalizable. Ajustes: boton **Hazanex HUD** (arriba a la derecha del menu principal y del de pausa).
Pestanas: Diseno, Detalle, Colores, Mapa, Marcas, Mobs.

## Disenos
* **Minimalist** - panel compacto: cara de la skin, XP, vida y comida en cuadrados, armadura.
* **Futurist** - visor de casco tipo Halo, ahora con **movimiento ligero**: el HUD se queda un poco atras al girar la
  cabeza y tiene un vaiven suave al caminar o correr (se puede desactivar o ajustar la intensidad).
* **Adventure** (nuevo) - inspirado en Hollow Knight: vasija circular = experiencia (el "alma" sube con el nivel y el
  numero queda en el centro), brazo plateado con **10 cabezas de tu skin** como vida, la comida debajo, hotbar con el
  mismo encabezado, oxigeno como burbujas encima de la hotbar, minimapa con anillo plateado y barra de mobs a juego.
  Animaciones opcionales: oleaje del alma, resplandor, temblor de las cabezas al recibir dano y pulso con poca vida.
* **Vanilla** - el HUD original de Minecraft con el minimapa y la barra de mobs en estilo Minecraft.

Los menus del mapa grande y de los puntos cambian de estilo con el diseno.

## Calidad visual
Iconos, marcos, discos y burbujas son texturas con antialiasing (sin pixeles marcados). El mapa se genera con
supermuestreo y filtro suave (opcion "Suavizado"); con mucho zoom en el mapa grande vuelven los bloques nitidos.

## Mapa y puntos de ruta
* Tu marcador es un **punto redondo con flecha** (color propio configurable) distinto de los puntos de ruta.
* Los puntos de ruta tienen **12 disenos** (rombo, circulo, diana, chincheta, estrella, bandera, casa, calavera, cruz,
  triangulo, cuadrado, corazon) y cualquier color.
* **H** abre el mapa grande (la primera vez muestra los controles), **J** abre el menu para crear un punto.

## Requisitos
Java 21, Fabric Loader y Fabric API para 1.21.1.

## Obtener el .jar con GitHub (sin instalar nada)
1. Crea un repositorio nuevo en github.com.
2. Sube el CONTENIDO de esta carpeta (incluida `.github`).
3. Pestana **Actions** -> "Compilar mod" -> espera el check verde.
4. Descarga el artefacto **hazanex-hud-jar**, descomprimelo y copia `hazanex-hud-1.4.0.jar` a `.minecraft/mods`.

## Texturas
Las texturas se generan con `assetgen/gen.py` (Python + Pillow + NumPy + SciPy) y estan en
`src/main/resources/assets/hazanexhud/textures/gui`.
