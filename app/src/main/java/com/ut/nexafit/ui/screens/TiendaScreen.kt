package com.ut.nexafit.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.ut.nexafit.model.Producto

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TiendaScreen(
    onBack: () -> Unit
) {
    val auth = FirebaseAuth.getInstance()
    val db = FirebaseFirestore.getInstance()
    val currentUser = auth.currentUser

    var productos by remember { mutableStateOf<List<Producto>>(emptyList()) }
    var carrito by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var categoriaSeleccionada by remember { mutableStateOf("Todos") }
    var cargando by remember { mutableStateOf(true) }
    var mensaje by remember { mutableStateOf<String?>(null) }
    var esStaff by remember { mutableStateOf(false) }
    var mostrarDialogoNuevo by remember { mutableStateOf(false) }

    fun cargarProductos() {
        cargando = true
        db.collection("productos")
            .get()
            .addOnSuccessListener { snapshot ->
                if (snapshot.isEmpty) {
                    // Autocarga inicial si no se puede entrar a Firebase Console
                    val iniciales = listOf(
                        Producto("", "Proteína Whey 2 lb", "Suplementos", 850.0, 15, "24g de proteína por toma, sabor chocolate."),
                        Producto("", "Creatina Monohidratada 300g", "Suplementos", 520.0, 20, "Micronizada pura, 60 servicios."),
                        Producto("", "Pre-Entreno Nitro", "Suplementos", 610.0, 12, "Energía y enfoque para entrenamiento intenso."),
                        Producto("", "Playera Dry-Fit NexaFit", "Ropa y Accesorios", 320.0, 25, "Tela transpirable deportiva, tallas S-XL."),
                        Producto("", "Shaker Mezclador 700ml", "Ropa y Accesorios", 180.0, 30, "Con rejilla mezcladora y compartimento.")
                    )
                    val batch = db.batch()
                    iniciales.forEach { prod ->
                        val ref = db.collection("productos").document()
                        batch.set(ref, prod.copy(id = ref.id))
                    }
                    batch.commit().addOnSuccessListener { cargarProductos() }
                } else {
                    productos = snapshot.documents.mapNotNull { doc ->
                        doc.toObject(Producto::class.java)?.copy(id = doc.id)
                    }
                    cargando = false
                }
            }
            .addOnFailureListener {
                cargando = false
                mensaje = "Error al cargar catálogo."
            }
    }

    LaunchedEffect(Unit) {
        if (currentUser != null) {
            db.collection("usuarios").document(currentUser.uid).get()
                .addOnSuccessListener { doc ->
                    val rol = doc.getString("rol") ?: "socio"
                    esStaff = rol != "socio"
                }
        }
        cargarProductos()
    }

    val productosFiltrados = if (categoriaSeleccionada == "Todos") {
        productos
    } else {
        productos.filter { it.categoria == categoriaSeleccionada }
    }

    val totalCarrito = carrito.entries.sumOf { (id, cantidad) ->
        val prod = productos.find { it.id == id }
        (prod?.precio ?: 0.0) * cantidad
    }
    val totalItems = carrito.values.sum()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Tienda NexaFit") },
                navigationIcon = {
                    TextButton(onClick = onBack) {
                        Text("← Volver")
                    }
                },
                actions = {
                    if (esStaff) {
                        TextButton(onClick = { mostrarDialogoNuevo = true }) {
                            Text("+ Producto")
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (totalItems > 0) {
                Surface(shadowElevation = 8.dp) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Artículos: $totalItems", fontWeight = FontWeight.Medium)
                            Text("Total: $${"%.2f".format(totalCarrito)}", fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = {
                                if (currentUser == null) return@Button
                                val batch = db.batch()
                                val itemsDetalle = carrito.mapNotNull { (id, cant) ->
                                    val p = productos.find { it.id == id } ?: return@mapNotNull null
                                    val refProd = db.collection("productos").document(id)
                                    val nuevoStock = (p.stock - cant).coerceAtLeast(0)
                                    batch.update(refProd, "stock", nuevoStock)
                                    mapOf(
                                        "productoId" to p.id,
                                        "nombre" to p.nombre,
                                        "cantidad" to cant,
                                        "precioUnitario" to p.precio
                                    )
                                }
                                val pedidoRef = db.collection("pedidos").document()
                                batch.set(
                                    pedidoRef,
                                    mapOf(
                                        "id" to pedidoRef.id,
                                        "uidSocio" to currentUser.uid,
                                        "correoSocio" to (currentUser.email ?: ""),
                                        "items" to itemsDetalle,
                                        "total" to totalCarrito,
                                        "estado" to "Pendiente de entrega en recepción",
                                        "fecha" to System.currentTimeMillis()
                                    )
                                )
                                batch.commit().addOnSuccessListener {
                                    carrito = emptyMap()
                                    mensaje = "Pedido registrado. Pasa a recepción para recoger y pagar."
                                    cargarProductos()
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Confirmar Pedido ($${"%.2f".format(totalCarrito)})")
                        }
                    }
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(vertical = 8.dp)
            ) {
                listOf("Todos", "Suplementos", "Ropa y Accesorios").forEach { cat ->
                    FilterChip(
                        selected = categoriaSeleccionada == cat,
                        onClick = { categoriaSeleccionada = cat },
                        label = { Text(cat) }
                    )
                }
            }

            if (mensaje != null) {
                Text(
                    text = mensaje!!,
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            if (cargando) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(productosFiltrados) { prod ->
                        val cantidadEnCarrito = carrito[prod.id] ?: 0
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = prod.nombre,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "$${"%.2f".format(prod.precio)}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(
                                    text = "${prod.categoria} • Stock: ${prod.stock}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = prod.descripcion,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Spacer(modifier = Modifier.height(12.dp))

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.End,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    if (cantidadEnCarrito > 0) {
                                        OutlinedButton(
                                            onClick = {
                                                val nueva = cantidadEnCarrito - 1
                                                carrito = if (nueva <= 0) {
                                                    carrito - prod.id
                                                } else {
                                                    carrito + (prod.id to nueva)
                                                }
                                            }
                                        ) {
                                            Text("-")
                                        }
                                        Text(
                                            text = "$cantidadEnCarrito",
                                            modifier = Modifier.padding(horizontal = 12.dp),
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            if (cantidadEnCarrito < prod.stock) {
                                                carrito = carrito + (prod.id to (cantidadEnCarrito + 1))
                                            }
                                        },
                                        enabled = prod.stock > cantidadEnCarrito
                                    ) {
                                        Text(if (prod.stock == 0) "Agotado" else "Agregar")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (mostrarDialogoNuevo) {
        var nombreNuevo by remember { mutableStateOf("") }
        var categoriaNueva by remember { mutableStateOf("Suplementos") }
        var precioNuevo by remember { mutableStateOf("") }
        var stockNuevo by remember { mutableStateOf("") }
        var descNueva by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { mostrarDialogoNuevo = false },
            title = { Text("Nuevo Producto") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = nombreNuevo, onValueChange = { nombreNuevo = it }, label = { Text("Nombre") })
                    OutlinedTextField(value = categoriaNueva, onValueChange = { categoriaNueva = it }, label = { Text("Categoría") })
                    OutlinedTextField(value = precioNuevo, onValueChange = { precioNuevo = it }, label = { Text("Precio") })
                    OutlinedTextField(value = stockNuevo, onValueChange = { stockNuevo = it }, label = { Text("Stock") })
                    OutlinedTextField(value = descNueva, onValueChange = { descNueva = it }, label = { Text("Descripción") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val precio = precioNuevo.toDoubleOrNull() ?: 0.0
                        val stock = stockNuevo.toIntOrNull() ?: 0
                        if (nombreNuevo.isNotBlank() && precio > 0) {
                            val ref = db.collection("productos").document()
                            val nuevo = Producto(ref.id, nombreNuevo.trim(), categoriaNueva.trim(), precio, stock, descNueva.trim())
                            ref.set(nuevo).addOnSuccessListener {
                                mostrarDialogoNuevo = false
                                cargarProductos()
                            }
                        }
                    }
                ) {
                    Text("Guardar")
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarDialogoNuevo = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}