package dev.ccsrasec.brcode.android.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.ccsrasec.brcode.domain.pix.PixKeyType
import dev.ccsrasec.brcode.presentation.GenerateUiState
import dev.ccsrasec.brcode.presentation.GenerateViewModel
import dev.ccsrasec.brcode.presentation.GeneratedCodeUi
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun GenerateScreen(
    snackbar: SnackbarHostState,
    modifier: Modifier = Modifier,
    viewModel: GenerateViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Gerar Pix copia e cola", style = MaterialTheme.typography.headlineSmall)
        state.result?.let { result ->
            GeneratedCard(
                result = result,
                onCopy = {
                    context.copyToClipboard(result.payload)
                    scope.launch { snackbar.showSnackbar("Código copiado") }
                },
                onNew = viewModel::clearResult,
            )
        } ?: GenerateForm(state, viewModel)
    }
}

@Composable
private fun GenerateForm(
    state: GenerateUiState,
    viewModel: GenerateViewModel,
) {
    Text("Tipo de chave", style = MaterialTheme.typography.labelLarge)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        state.keyTypeOptions.chunked(3).forEach { row ->
            androidx.compose.foundation.layout.Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { option ->
                    FilterChip(
                        selected = option.type == state.keyType,
                        onClick = { viewModel.onKeyTypeChange(option.type) },
                        label = { Text(option.label) },
                    )
                }
            }
        }
    }
    FormField(
        label = "Chave Pix",
        value = state.key,
        onValueChange = viewModel::onKeyChange,
        error = state.keyError,
        placeholder = state.keyPlaceholder,
        keyboardType = keyboardFor(state.keyType),
    )
    FormField(
        label = "Nome do recebedor",
        value = state.merchantName,
        onValueChange = viewModel::onMerchantNameChange,
        error = state.merchantNameError,
        supporting = "Sai sem acento, em maiúsculas, até 25 caracteres",
        capitalization = KeyboardCapitalization.Words,
    )
    FormField(
        label = "Cidade",
        value = state.merchantCity,
        onValueChange = viewModel::onMerchantCityChange,
        error = state.merchantCityError,
        supporting = "Até 15 caracteres",
        capitalization = KeyboardCapitalization.Words,
    )
    FormField(
        label = "Valor (opcional)",
        value = state.amount,
        onValueChange = viewModel::onAmountChange,
        error = state.amountError,
        placeholder = "0,00",
        supporting = "Em branco: quem paga digita o valor",
        keyboardType = KeyboardType.Decimal,
    )
    FormField(
        label = "Identificador (opcional)",
        value = state.txid,
        onValueChange = viewModel::onTxidChange,
        error = state.txidError,
        supporting = "Até 25 letras ou números",
        capitalization = KeyboardCapitalization.Characters,
    )
    Button(
        onClick = viewModel::generate,
        enabled = !state.isGenerating,
        modifier = Modifier.fillMaxWidth(),
    ) {
        if (state.isGenerating) CircularProgressIndicator(modifier = Modifier.padding(2.dp)) else Text("Gerar código")
    }
}

@Composable
private fun FormField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    error: String?,
    placeholder: String? = null,
    supporting: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it) } },
        isError = error != null,
        supportingText = (error ?: supporting)?.let { { Text(it) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, capitalization = capitalization),
        modifier = Modifier.fillMaxWidth(),
    )
}

private fun keyboardFor(type: PixKeyType): KeyboardType =
    when (type) {
        PixKeyType.CPF, PixKeyType.CNPJ -> KeyboardType.Text
        PixKeyType.EMAIL -> KeyboardType.Email
        PixKeyType.PHONE -> KeyboardType.Phone
        PixKeyType.RANDOM -> KeyboardType.Ascii
    }

@Composable
private fun GeneratedCard(
    result: GeneratedCodeUi,
    onCopy: () -> Unit,
    onNew: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            QrCodeImage(result.payload)
            Text(result.merchantName, style = MaterialTheme.typography.titleMedium)
            Text("${result.merchantCity} · ${result.maskedKey}", style = MaterialTheme.typography.bodyMedium)
            Text(result.amountText, style = MaterialTheme.typography.titleLarge)
            Text("Identificador: ${result.txidText}", style = MaterialTheme.typography.bodySmall)
            Text(result.payload, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
            if (!result.savedToHistory) {
                Text(
                    "Não foi possível salvar no histórico, mas o código é válido.",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Button(onClick = onCopy, modifier = Modifier.fillMaxWidth()) { Text("Copiar código") }
            OutlinedButton(onClick = onNew, modifier = Modifier.fillMaxWidth()) { Text("Gerar outro") }
        }
    }
}
