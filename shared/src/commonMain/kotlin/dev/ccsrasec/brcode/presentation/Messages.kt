package dev.ccsrasec.brcode.presentation

import dev.ccsrasec.brcode.domain.emv.BrCodeError
import dev.ccsrasec.brcode.domain.emv.BrCodeSpec
import dev.ccsrasec.brcode.domain.emv.FieldProblem
import dev.ccsrasec.brcode.domain.emv.PointOfInitiation
import dev.ccsrasec.brcode.domain.money.MoneyError
import dev.ccsrasec.brcode.domain.pix.MerchantTextError
import dev.ccsrasec.brcode.domain.pix.PixKeyError
import dev.ccsrasec.brcode.domain.pix.PixKeyType
import dev.ccsrasec.brcode.domain.pix.PixKeyValidator
import dev.ccsrasec.brcode.domain.pix.Txid
import dev.ccsrasec.brcode.domain.pix.TxidError

/** Textos em pt-BR num só lugar, para Android e iOS mostrarem exatamente a mesma mensagem. */
internal object Messages {
    fun keyTypeLabel(type: PixKeyType): String =
        when (type) {
            PixKeyType.CPF -> "CPF"
            PixKeyType.CNPJ -> "CNPJ"
            PixKeyType.EMAIL -> "E-mail"
            PixKeyType.PHONE -> "Celular"
            PixKeyType.RANDOM -> "Aleatória"
        }

    fun keyPlaceholder(type: PixKeyType): String =
        when (type) {
            PixKeyType.CPF -> "000.000.000-00"
            PixKeyType.CNPJ -> "00.000.000/0000-00"
            PixKeyType.EMAIL -> "nome@exemplo.com"
            PixKeyType.PHONE -> "(11) 90000-0000"
            PixKeyType.RANDOM -> "00000000-0000-0000-0000-000000000000"
        }

    fun of(error: PixKeyError): String =
        when (error) {
            PixKeyError.Empty -> {
                "Informe a chave Pix."
            }

            PixKeyError.TooLong -> {
                "A chave passa de ${PixKeyValidator.MAX_KEY_LENGTH} caracteres."
            }

            is PixKeyError.InvalidCheckDigits -> {
                "${keyTypeLabel(error.type)} com dígito verificador inválido."
            }

            is PixKeyError.InvalidFormat -> {
                when (error.type) {
                    PixKeyType.CPF -> "CPF deve ter 11 dígitos."
                    PixKeyType.CNPJ -> "CNPJ deve ter 14 caracteres (12 letras ou números e 2 dígitos)."
                    PixKeyType.EMAIL -> "E-mail inválido."
                    PixKeyType.PHONE -> "Celular deve ter DDD e número, ex.: (11) 90000-0000."
                    PixKeyType.RANDOM -> "Chave aleatória deve estar no formato UUID."
                }
            }
        }

    fun ofName(error: MerchantTextError): String =
        when (error) {
            MerchantTextError.Empty -> "Informe o nome do recebedor (letras ou números)."
        }

    fun ofCity(error: MerchantTextError): String =
        when (error) {
            MerchantTextError.Empty -> "Informe a cidade (letras ou números)."
        }

    fun of(error: MoneyError): String =
        when (error) {
            MoneyError.Empty -> "Informe o valor."
            MoneyError.InvalidFormat -> "Valor inválido. Use, por exemplo, 1.234,56."
            MoneyError.TooManyDecimals -> "Use no máximo duas casas decimais."
            MoneyError.Zero -> "O valor deve ser maior que zero."
            MoneyError.TooLarge -> "Valor acima do limite do BR Code."
        }

    fun of(error: TxidError): String =
        when (error) {
            TxidError.TooLong -> "Identificador com no máximo ${Txid.MAX_LENGTH} caracteres."
            TxidError.InvalidCharacters -> "Identificador aceita só letras sem acento e números."
        }

    fun of(error: BrCodeError): String =
        when (error) {
            BrCodeError.Empty -> {
                "Cole um código Pix copia e cola."
            }

            is BrCodeError.Malformed -> {
                "Estrutura inválida perto da posição ${error.position}. O código pode estar incompleto."
            }

            BrCodeError.MissingCrc -> {
                "O código não termina com o CRC (campo 63)."
            }

            is BrCodeError.CrcMismatch -> {
                "CRC não confere: o código diz ${error.found}, o calculado é ${error.expected}. Ele foi alterado ou copiado pela metade."
            }

            is BrCodeError.DuplicateField -> {
                "O campo ${error.id} aparece mais de uma vez."
            }

            is BrCodeError.MissingField -> {
                "Falta o campo obrigatório ${error.id} (${fieldLabel(error.id)})."
            }

            is BrCodeError.InvalidField -> {
                "Campo ${error.id} (${fieldLabel(error.id)}): ${problem(error.problem)}."
            }

            BrCodeError.NotPix -> {
                "Não é um código Pix: falta o identificador br.gov.bcb.pix."
            }

            BrCodeError.DynamicCodeNotSupported -> {
                "Código Pix dinâmico (com URL). Este app lê só códigos estáticos."
            }
        }

    fun pointOfInitiation(value: PointOfInitiation): String =
        when (value) {
            PointOfInitiation.REUSABLE -> "Reutilizável"
            PointOfInitiation.SINGLE_USE -> "Uso único"
            PointOfInitiation.NOT_INFORMED -> "Não informado (reutilizável)"
        }

    private fun fieldLabel(id: String): String =
        when (id.substringAfter('.', missingDelimiterValue = "")) {
            BrCodeSpec.KEY_SUBFIELD -> "chave Pix"
            BrCodeSpec.TXID_SUBFIELD -> "identificador"
            else -> BrCodeSpec.fieldName(id.substringBefore('.'))
        }

    private fun problem(problem: FieldProblem): String =
        when (problem) {
            FieldProblem.EMPTY -> "vazio"
            FieldProblem.TOO_LONG -> "maior que o tamanho permitido pelo padrão"
            FieldProblem.UNEXPECTED_VALUE -> "valor diferente do exigido pelo padrão"
            FieldProblem.BAD_FORMAT -> "formato inválido"
        }
}
