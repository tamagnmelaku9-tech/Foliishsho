package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AirportShuttle
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.ElectricRickshaw
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.data.model.VehicleType

fun vehicleIcon(type: VehicleType): ImageVector =
  when (type) {
    VehicleType.BAJAJ -> Icons.Default.ElectricRickshaw
    VehicleType.AUTOMOBILE -> Icons.Default.DirectionsCar
    VehicleType.MINIBUS -> Icons.Default.AirportShuttle
    VehicleType.TRUCK -> Icons.Default.LocalShipping
    VehicleType.MOTORBIKE -> Icons.Default.TwoWheeler
  }
