package cl.mlopez.recordatorios.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun AuthRoute(viewModel: AuthViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    AuthScreen(
        uiState = uiState,
        onEmail = viewModel::cambiarEmail,
        onContrasena = viewModel::cambiarContrasena,
        onEnviar = viewModel::enviar,
        onAlternarModo = viewModel::alternarModo,
    )
}

@Composable
fun AuthScreen(
    uiState: AuthUiState,
    onEmail: (String) -> Unit,
    onContrasena: (String) -> Unit,
    onEnviar: () -> Unit,
    onAlternarModo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(modifier = modifier) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Recordatorios", style = MaterialTheme.typography.headlineMedium)
            Text(
                if (uiState.esRegistro) "Crear una cuenta" else "Iniciar sesión",
                style = MaterialTheme.typography.titleMedium,
            )
            OutlinedTextField(
                value = uiState.email,
                onValueChange = onEmail,
                label = { Text("Correo electrónico") },
                singleLine = true,
                enabled = !uiState.enCurso,
                isError = uiState.email.isNotBlank() && !uiState.emailValido,
                supportingText = {
                    if (uiState.email.isNotBlank() && !uiState.emailValido) Text("Error: correo no válido")
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = uiState.contrasena,
                onValueChange = onContrasena,
                label = { Text("Contraseña") },
                singleLine = true,
                enabled = !uiState.enCurso,
                visualTransformation = PasswordVisualTransformation(),
                supportingText = { Text("Mínimo 6 caracteres") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth(),
            )
            uiState.error?.let { mensaje ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { liveRegion = LiveRegionMode.Polite },
                ) {
                    Text(
                        "⚠ $mensaje",
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
            Button(onClick = onEnviar, enabled = uiState.puedeEnviar, modifier = Modifier.fillMaxWidth()) {
                if (uiState.enCurso) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text("  Verificando…")
                } else {
                    Text(if (uiState.esRegistro) "Crear cuenta" else "Iniciar sesión")
                }
            }
            TextButton(onClick = onAlternarModo, enabled = !uiState.enCurso) {
                Text(if (uiState.esRegistro) "¿Ya tienes cuenta? Inicia sesión" else "¿No tienes cuenta? Regístrate")
            }
        }
    }
}

/** Pantalla breve mientras se comprueba si existe una sesión guardada. */
@Composable
fun VerificandoSesionScreen(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator()
        Text("Verificando sesión…")
    }
}
