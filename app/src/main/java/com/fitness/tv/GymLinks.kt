package com.fitness.tv

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import java.net.URI

private val destinations = mapOf("membership" to "Membership enquiries","social" to "Gym social page","contact" to "Contact the gym")
private fun validDestination(value:String) = runCatching {
    val uri = URI(value)
    uri.scheme.equals("https",true) && uri.host != null && uri.userInfo == null && value.length <= 512
}.getOrDefault(false)

@Composable fun DestinationEditor(owner:Owner){
    destinations.forEach { (key,label) ->
        var value by remember { mutableStateOf(owner.get(key)) }
        var message by remember { mutableStateOf("") }
        OutlinedTextField(value,{value=it.take(512)},label={ Text(label+" URL") },singleLine=true)
        Action("Save "+label.lowercase()){
            val url=value.trim()
            if(url.isEmpty() || validDestination(url)){
                owner.put(key,url)
                message=if(url.isEmpty()) "QR code removed" else "Destination saved"
            }else message="Enter a complete HTTPS address"
        }
        if(message.isNotEmpty()) Copy(message,16,mist)
    }
}

@Composable fun GymLinks(owner:Owner){
    for((key,label) in destinations){
        val url=owner.get(key)
        if(!validDestination(url)) continue
        Row(horizontalArrangement=Arrangement.spacedBy(16.dp)){
            LinkCode(url)
            Column{Copy(label,22,bold=true);Copy(URI(url).host,16,mist)}
        }
    }
}

@Composable fun LinkCode(url:String){
        val code=remember(url){QRCodeWriter().encode(url,BarcodeFormat.QR_CODE,0,0)}
            Canvas(Modifier.size(150.dp).background(Color.White)){
                val cell=kotlin.math.floor(size.minDimension/code.width)
                val origin=(size.minDimension-cell*code.width)/2
                for(y in 0 until code.height) for(x in 0 until code.width){
                    if(code[x,y]) drawRect(Color.Black,Offset(origin+x*cell,origin+y*cell),Size(cell,cell))
                }
            }
}
