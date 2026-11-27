import scala.util.{Failure, Success, Try}

// ============================================================
//  Excepciones personalizadas
//  Se definen fuera del objeto para que getSimpleName
//  devuelva un nombre limpio al mostrar los errores.
// ============================================================

/** Se lanza cuando el mensaje es nulo o vacío. */
class MensajeInvalidoException(msg: String) extends RuntimeException(msg)

/** Se lanza cuando la clave está fuera del rango permitido. */
class ClaveInvalidaException(msg: String) extends RuntimeException(msg)

/** Se lanza cuando un carácter no puede ser procesado por la estrategia. */
class CaracterNoSoportadoException(msg: String) extends RuntimeException(msg)

object MiniProyectoCifrado {

  /** Valor absoluto máximo aceptado para cualquier clave. */
  val ClaveMaxima: Int = 1000

  // ----------------------------------------------------------
  //  Función de orden superior (motor de cifrado)
  // ----------------------------------------------------------

  /**
   * Motor de cifrado: aplica una estrategia de transformación
   * a cada carácter del mensaje.
   *
   * @param mensaje texto a procesar
   * @param clave   clave entera usada por la estrategia
   * @param cifrado función (Char, Int) => Char que transforma cada carácter
   * @return Success con el texto transformado, o Failure con la excepción capturada
   */
  def procesarMensaje(mensaje: String, clave: Int, cifrado: (Char, Int) => Char): Try[String] =
    Try {
      // Validación de la estrategia
      if (cifrado == null)
        throw new IllegalArgumentException("La función de cifrado no puede ser nula.")

      // Validación del mensaje (nulo o vacío)
      if (mensaje == null || mensaje.isEmpty)
        throw new MensajeInvalidoException("El mensaje no puede ser nulo ni vacío.")

      // Validación de la clave (se comparan los límites para evitar el
      // problema de Int.MinValue.abs, que sigue siendo negativo)
      if (clave < -ClaveMaxima || clave > ClaveMaxima)
        throw new ClaveInvalidaException(
          s"La clave $clave está fuera del rango permitido [-$ClaveMaxima, $ClaveMaxima]."
        )

      // Transformación de cada carácter con map (colección inmutable)
      mensaje.map(c => cifrado(c, clave))
    }

  // ----------------------------------------------------------
  //  Estrategia 1: Cifrado César
  // ----------------------------------------------------------

  /**
   * Desplaza cada letra k posiciones: E(x, k) = (pos(x) + k) mod 26.
   * Conserva mayúsculas y minúsculas. Cualquier otro carácter lanza
   * CaracterNoSoportadoException.
   *
   * Se usa Math.floorMod porque el operador % devuelve negativos con
   * claves negativas, lo que rompería el descifrado (k = -3).
   */
  val cesar: (Char, Int) => Char = (c, k) =>
    if (c >= 'A' && c <= 'Z') ('A' + Math.floorMod(c - 'A' + k, 26)).toChar
    else if (c >= 'a' && c <= 'z') ('a' + Math.floorMod(c - 'a' + k, 26)).toChar
    else throw new CaracterNoSoportadoException(s"Carácter no soportado por César: '$c'.")

  // ----------------------------------------------------------
  //  Estrategia 2: Cifrado XOR
  // ----------------------------------------------------------

  /**
   * Aplica E(x, k) = ASCII(x) ⊕ k con el operador ^.
   * Es su propia inversa: (a ^ k) ^ k == a.
   *
   * La clave se restringe a 0..127 para que el resultado siga siendo ASCII.
   * Los caracteres con código > 127 no están soportados.
   */
  val xor: (Char, Int) => Char = (c, k) => {
    if (c.toInt > 127)
      throw new CaracterNoSoportadoException(s"Carácter no ASCII no soportado por XOR: '$c'.")
    if (k < 0 || k > 127)
      throw new ClaveInvalidaException(s"La clave XOR debe estar entre 0 y 127 (recibida: $k).")
    (c.toInt ^ k).toChar
  }

  // ----------------------------------------------------------
  //  Utilidad de impresión
  // ----------------------------------------------------------

  /** Muestra un resultado exitoso o el error capturado, sin detener el programa. */
  def mostrar(etiqueta: String, resultado: Try[String]): Unit =
    resultado match {
      case Success(texto) =>
        println(s"${etiqueta.padTo(38, ' ')} -> $texto")
      case Failure(e) =>
        println(s"${etiqueta.padTo(38, ' ')} -> ERROR [${e.getClass.getSimpleName}]: ${e.getMessage}")
    }

  // ----------------------------------------------------------
  //  Programa principal: pruebas
  // ----------------------------------------------------------

  def main(args: Array[String]): Unit = {

    // ---- 1. Caso César ----
    println("=== Caso César ===")
    val cifradoCesar = procesarMensaje("FUNCIONAL", 3, cesar)
    mostrar("Cifrar 'FUNCIONAL' (k=3)", cifradoCesar)
    // flatMap encadena el descifrado solo si el cifrado fue exitoso
    mostrar("Descifrar (k=-3)", cifradoCesar.flatMap(c => procesarMensaje(c, -3, cesar)))
    mostrar("Ejemplo del enunciado 'AD' (k=1)", procesarMensaje("AD", 1, cesar))

    // ---- 2. Caso XOR ----
    println("\n=== Caso XOR ===")
    val cifradoXor = procesarMensaje("scala", 5, xor)
    mostrar("Cifrar 'scala' (k=5)", cifradoXor)
    // La misma función y la misma clave recuperan el original
    mostrar("Descifrar (misma k=5)", cifradoXor.flatMap(c => procesarMensaje(c, 5, xor)))

    // ---- 3. Manejo de errores ----
    println("\n=== Manejo de errores ===")
    mostrar("1. Mensaje vacío",               procesarMensaje("", 3, cesar))
    mostrar("2. Mensaje nulo",                procesarMensaje(null, 3, cesar))
    mostrar("3. César, clave 5000",           procesarMensaje("HOLA", 5000, cesar))
    mostrar("4. César, clave Int.MinValue",   procesarMensaje("HOLA", Int.MinValue, cesar))
    mostrar("5. César, 'Hola Mundo!'",        procesarMensaje("Hola Mundo!", 3, cesar))
    mostrar("6. XOR, 'ñandú' (no ASCII)",     procesarMensaje("ñandú", 5, xor))
    mostrar("7. XOR, clave 200",              procesarMensaje("scala", 200, xor))
    mostrar("8. XOR, clave -1",               procesarMensaje("scala", -1, xor))
  }
}