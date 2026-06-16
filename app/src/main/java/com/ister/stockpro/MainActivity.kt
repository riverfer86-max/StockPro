package com.ister.stockpro

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
// SOLUCIÓN AL ERROR 1: Importamos el tema generado por Android Studio
import com.ister.stockpro.ui.theme.StockProTheme

// =================================================================
// SECCIÓN 1: EL MODELO DE DATOS (Capa Model)
// =================================================================
data class Producto(
    val id: Int,
    val nombre: String,
    val descripcion: String,
    val precio: Double,
    val stockActual: Int
)

// =================================================================
// SECCIÓN 2: EL CEREBRO DE LA APP (Capa ViewModel)
// =================================================================
class StockViewModel : ViewModel() {

    private val _productos = mutableStateListOf(
        Producto(1, "Taladro Inalámbrico", "Taladro 20V con batería", 120.0, 10),
        Producto(2, "Martillo Pro", "Martillo de acero forjado", 15.5, 3),
        Producto(3, "Caja de Clavos", "Clavos de 2 pulgadas (100u)", 5.0, 50),
        Producto(4, "Sierra Circular", "Sierra de disco 1500W", 85.0, 0),
        Producto(5, "Cinta Métrica", "Cinta de 5 metros", 8.0, 4),
        Producto(6, "Destornillador", "Juego de 6 piezas", 12.0, 15)
    )

    val productos: List<Producto> get() = _productos

    fun obtenerProducto(id: Int): Producto? {
        return _productos.find { it.id == id }
    }

    fun actualizarStock(id: Int, cambio: Int) {
        val index = _productos.indexOfFirst { it.id == id }
        if (index != -1) {
            val producto = _productos[index]
            val nuevoStock = producto.stockActual + cambio
            if (nuevoStock >= 0) {
                _productos[index] = producto.copy(stockActual = nuevoStock)
            }
        }
    }

    fun calcularValorTotalInventario(): Double {
        return _productos.sumOf { it.precio * it.stockActual }
    }

    fun obtenerProductosEnRiesgo(): List<Producto> {
        return _productos.filter { it.stockActual < 5 }
    }

    fun obtenerTotalSinStock(): Int {
        return _productos.count { it.stockActual == 0 }
    }
}

// =================================================================
// SECCIÓN 3: ACTIVIDAD PRINCIPAL (Capa Vista - Entry Point)
// =================================================================
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            StockProTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppNavigation()
                }
            }
        }
    }
}

// =================================================================
// SECCIÓN 4: ENRUTAMIENTO Y PANTALLAS (Capa Vista - UI)
// =================================================================
@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val stockViewModel: StockViewModel = viewModel()

    NavHost(navController = navController, startDestination = "pantalla1") {

        // PANTALLA 1: INGRESO DE OPERARIO
        composable("pantalla1") {
            var nombre by remember { mutableStateOf("") }

            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("Bienvenido a StockPro", fontSize = 26.sp, modifier = Modifier.padding(bottom = 20.dp))
                TextField(
                    value = nombre,
                    onValueChange = { nombre = it },
                    label = { Text("Nombre del Operario") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = { navController.navigate("pantalla2/$nombre") },
                    enabled = nombre.trim().length >= 3
                ) {
                    Text("Ingresar al Sistema")
                }
            }
        }

        // PANTALLA 2: CATÁLOGO DE INVENTARIO
        composable(
            route = "pantalla2/{operario}",
            arguments = listOf(navArgument("operario") { type = NavType.StringType })
        ) { backStackEntry ->
            val operario = backStackEntry.arguments?.getString("operario") ?: "Desconocido"
            var verSoloCritico by remember { mutableStateOf(false) }

            val listaMostrar = if (verSoloCritico) {
                stockViewModel.obtenerProductosEnRiesgo()
            } else {
                stockViewModel.productos
            }

            Scaffold(
                floatingActionButton = {
                    FloatingActionButton(onClick = { navController.navigate("pantalla4") }) {
                        Text("Ver Reporte", modifier = Modifier.padding(horizontal = 12.dp))
                    }
                }
            ) { padding ->
                Column(modifier = Modifier.padding(padding).fillMaxSize()) {
                    Text("Operario activo: $operario", fontSize = 18.sp, modifier = Modifier.padding(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Button(onClick = { verSoloCritico = false }, modifier = Modifier.weight(1f)) { Text("Ver Todo") }
                        Button(onClick = { verSoloCritico = true }, modifier = Modifier.weight(1f)) { Text("Stock Crítico") }
                    }

                    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                        items(listaMostrar) { producto ->
                            Card(
                                onClick = { navController.navigate("pantalla3/${producto.id}") },
                                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(producto.nombre, style = MaterialTheme.typography.titleMedium)
                                    // SOLUCIÓN AL ERROR 2: Se añade la barra de escape '\' antes del '$'
                                    Text("Precio Unitario: \$${producto.precio}")
                                    Text(
                                        text = "Stock: ${producto.stockActual}",
                                        color = if (producto.stockActual < 5) Color.Red else Color.Unspecified
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // PANTALLA 3: EDICIÓN DE STOCK
        composable(
            route = "pantalla3/{id}",
            arguments = listOf(navArgument("id") { type = NavType.IntType })
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getInt("id") ?: 0
            val producto = stockViewModel.obtenerProducto(id)

            if (producto != null) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(producto.nombre, fontSize = 28.sp)
                    Text(producto.descripcion, fontSize = 16.sp, color = Color.Gray, modifier = Modifier.padding(bottom = 20.dp))
                    Text("Cantidad Actual: ${producto.stockActual}", fontSize = 24.sp)

                    Row(modifier = Modifier.padding(vertical = 24.dp)) {
                        Button(
                            onClick = { stockViewModel.actualizarStock(id, -1) },
                            enabled = producto.stockActual > 0,
                            modifier = Modifier.padding(end = 16.dp)
                        ) {
                            Text("-1", fontSize = 20.sp)
                        }
                        Button(
                            onClick = { stockViewModel.actualizarStock(id, 1) }
                        ) {
                            Text("+1", fontSize = 20.sp)
                        }
                    }

                    Button(onClick = { navController.popBackStack() }, modifier = Modifier.fillMaxWidth()) {
                        Text("Guardar y Volver")
                    }
                }
            }
        }

        // PANTALLA 4: REPORTE GENERAL
        composable("pantalla4") {
            val totalInvertido = stockViewModel.calcularValorTotalInventario()
            val totalSinStock = stockViewModel.obtenerTotalSinStock()

            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("Inversión Total de Inventario", fontSize = 20.sp)
                Text(
                    // SOLUCIÓN AL ERROR 3: Se añade la barra de escape '\' en el formato de texto
                    text = String.format("\$%.2f", totalInvertido),
                    fontSize = 42.sp,
                    color = Color(0xFF2E7D32),
                    modifier = Modifier.padding(bottom = 24.dp)
                )

                Text(
                    text = "Productos agotados (Stock 0): $totalSinStock",
                    fontSize = 18.sp,
                    color = Color.Red
                )

                Spacer(modifier = Modifier.height(40.dp))
                Button(onClick = { navController.popBackStack() }, modifier = Modifier.fillMaxWidth()) {
                    Text("Volver al Catálogo")
                }
            }
        }
    }
}