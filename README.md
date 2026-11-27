# Mini Proyecto: Higher Order Functions en Criptografía

**Asignatura:** Programación Funcional y Reactiva
**Lenguaje:** Scala (2.13 o 3)
**Entrega:** Semana 8

## 1. Objetivos

- Aplicar funciones de orden superior (*Higher Order Functions*).
- Usar funciones como parámetro para definir estrategias de cifrado dinámicas.
- Transformar colecciones inmutables con `map`.
- Manejar excepciones y validar datos de entrada.

## 2. Descripción

Se implementa un **motor de cifrado** (`procesarMensaje`) que recibe una función de transformación `(Char, Int) => Char` como parámetro. Con él se construyen dos métodos de cifrado:

| Método | Fórmula | Inversa |
|--------|---------|---------|
| César | `E(x, k) = (pos(x) + k) mod 26` | Misma función con `-k` |
| XOR | `E(x, k) = ASCII(x) ⊕ k` | Misma función con la misma `k` |

## 3. Estructura del repositorio

```
.
├── README.md
└── MiniProyectoCifrado.scala
```

## 4. Ejecución

Con [scala-cli](https://scala-cli.virtuslab.org/):

```bash
scala-cli run MiniProyectoCifrado.scala
```

O con el compilador clásico:

```bash
scalac MiniProyectoCifrado.scala
scala MiniProyectoCifrado
```

## 5. Desarrollo

### 5.1 Función de orden superior

```scala
def procesarMensaje(mensaje: String, clave: Int, cifrado: (Char, Int) => Char): Try[String] =
  Try {
    if (cifrado == null) throw new IllegalArgumentException("La función de cifrado no puede ser nula.")
    if (mensaje == null || mensaje.isEmpty)
      throw new MensajeInvalidoException("El mensaje no puede ser nulo ni vacío.")
    if (clave < -ClaveMaxima || clave > ClaveMaxima)
      throw new ClaveInvalidaException(s"La clave $clave está fuera del rango permitido [-$ClaveMaxima, $ClaveMaxima].")

    mensaje.map(c => cifrado(c, clave))
  }
```

- Recibe la estrategia de cifrado como **parámetro** (`(Char, Int) => Char`).
- Aplica la transformación a cada carácter con `map`.
- Devuelve un `Try[String]`: `Success` con el resultado o `Failure` con la excepción capturada.

### 5.2 Estrategia César

```scala
val cesar: (Char, Int) => Char = (c, k) =>
  if (c >= 'A' && c <= 'Z') ('A' + Math.floorMod(c - 'A' + k, 26)).toChar
  else if (c >= 'a' && c <= 'z') ('a' + Math.floorMod(c - 'a' + k, 26)).toChar
  else throw new CaracterNoSoportadoException(s"Carácter no soportado por César: '$c'.")
```

Se usa `Math.floorMod` en lugar de `%` porque el operador `%` de Scala devuelve valores negativos con claves negativas (por ejemplo `-3`), lo que rompería el descifrado.

### 5.3 Estrategia XOR

```scala
val xor: (Char, Int) => Char = (c, k) => {
  if (c.toInt > 127)
    throw new CaracterNoSoportadoException(s"Carácter no ASCII no soportado por XOR: '$c'.")
  if (k < 0 || k > 127)
    throw new ClaveInvalidaException(s"La clave XOR debe estar entre 0 y 127 (recibida: $k).")
  (c.toInt ^ k).toChar
}
```

Restringir la clave a `0..127` garantiza que el resultado siga siendo un carácter ASCII.

### 5.4 Excepciones personalizadas

| Excepción | Cuándo se lanza |
|-----------|-----------------|
| `MensajeInvalidoException` | Mensaje nulo o vacío |
| `ClaveInvalidaException` | Clave fuera de rango |
| `CaracterNoSoportadoException` | Carácter que la estrategia no puede procesar |

## 6. Resultados

### 6.1 Caso César

| Paso | Entrada | Clave | Resultado |
|------|---------|-------|-----------|
| Cifrar | `FUNCIONAL` | 3 | `IXQFLRQDO` |
| Descifrar | `IXQFLRQDO` | -3 | `FUNCIONAL` |

Detalle: F→I, U→X, N→Q, C→F, I→L, O→R, N→Q, A→D, L→O.

Verificación del ejemplo del enunciado: `AD` con `k = 1` produce `BE`.

### 6.2 Caso XOR

| Carácter | ASCII | XOR 5 | Resultado | Cifrado |
|----------|-------|-------|-----------|---------|
| s | 115 | 115 ⊕ 5 | 118 | v |
| c | 99 | 99 ⊕ 5 | 102 | f |
| a | 97 | 97 ⊕ 5 | 100 | d |
| l | 108 | 108 ⊕ 5 | 105 | i |
| a | 97 | 97 ⊕ 5 | 100 | d |

| Paso | Entrada | Clave | Resultado |
|------|---------|-------|-----------|
| Cifrar | `scala` | 5 | `vfdid` |
| Descifrar (misma clave) | `vfdid` | 5 | `scala` |

### 6.3 Manejo de errores

Todos los fallos se capturan con `Try` y se muestran sin que el programa termine abruptamente.

| # | Prueba | Excepción capturada |
|---|--------|---------------------|
| 1 | Mensaje `""` (vacío) | `MensajeInvalidoException` |
| 2 | Mensaje `null` | `MensajeInvalidoException` |
| 3 | César con clave `5000` | `ClaveInvalidaException` |
| 4 | César con clave `Int.MinValue` | `ClaveInvalidaException` |
| 5 | César con `"Hola Mundo!"` (espacio y signo `!`) | `CaracterNoSoportadoException` |
| 6 | XOR con `"ñandú"` (no ASCII) | `CaracterNoSoportadoException` |
| 7 | XOR con clave `200` | `ClaveInvalidaException` |
| 8 | XOR con clave `-1` | `ClaveInvalidaException` |

## 7. Preguntas para reflexionar

**¿Por qué XOR es su propia inversa con el mismo operador `^`, mientras que César requiere invertir el signo de la clave?**
XOR cumple `(a ⊕ k) ⊕ k = a`, porque `k ⊕ k = 0` y `a ⊕ 0 = a`: cada bit se invierte dos veces y vuelve a su valor original. Es una operación **involutiva**. César, en cambio, es una suma modular: para deshacer `+k` hay que aplicar `-k` (equivalente a `26 - k`), por lo que el signo de la clave debe invertirse.

**¿Qué ventajas ofrece `map` sobre un bucle `for` tradicional?**
- Es declarativo: expresa *qué* se transforma y no *cómo* iterar.
- No requiere variables mutables ni índices, lo que evita errores de límites.
- Mantiene la inmutabilidad: devuelve una nueva colección sin modificar el mensaje original.
- Se compone fácilmente con otras funciones (`flatMap`, `filter`, etc.) y es más corto y legible.

**¿Cómo ayuda el tipado estático a prevenir errores al pasar funciones como argumentos?**
El compilador exige que la función tenga exactamente la firma `(Char, Int) => Char`. Si se pasa una función con otros tipos o con distinta cantidad de parámetros, el error aparece en **tiempo de compilación** y no en ejecución. Además, el tipo de retorno `Try[String]` obliga a quien llama a considerar el caso de fallo.

## 8. Conclusiones

- Las funciones de orden superior permiten separar el *motor* (recorrer y validar) de la *estrategia* (cómo se transforma cada carácter), de modo que agregar un nuevo cifrado solo requiere una nueva lambda.
- `Try` permite manejar los errores como valores, sin `try/catch` dispersos.
- El uso de `map` sobre cadenas inmutables produce código corto, seguro y fácil de probar.
