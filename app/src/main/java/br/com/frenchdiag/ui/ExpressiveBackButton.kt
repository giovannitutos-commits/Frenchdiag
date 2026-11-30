package br.com.frenchdiag.ui
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
@Composable internal fun ExpressiveBackButton(onBack:()->Unit,modifier:Modifier=Modifier){
    val source=remember{MutableInteractionSource()}
    val expressive=LocalAppVisualStyle.current=="EXPRESSIVE"
    AppIconHint("Voltar"){FilledTonalIconButton(onBack,interactionSource=source,modifier=modifier.size(48.dp),shape=if(expressive)expressiveControlShape(source)else if(LocalAppVisualStyle.current=="CLASSIC")androidx.compose.foundation.shape.RoundedCornerShape(4.dp)else CircleShape,colors=IconButtonDefaults.filledTonalIconButtonColors(containerColor=if(LocalAppVisualStyle.current=="HYPEROS")MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.primary.copy(alpha=.13f),contentColor=if(LocalAppVisualStyle.current=="HYPEROS")MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary)){
        Icon(AppMaterialIcons.ArrowBack,"Voltar",Modifier.size(26.dp))
    }}
}

@Composable internal fun SettingsBackHeader(title:String,onBack:()->Unit,modifier:Modifier=Modifier){
    androidx.compose.foundation.layout.Row(modifier.then(Modifier.fillMaxWidth()).heightIn(min=56.dp),verticalAlignment=androidx.compose.ui.Alignment.CenterVertically,horizontalArrangement=androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)){
        ExpressiveBackButton(onBack)
        Text(title,Modifier.weight(1f),style=MaterialTheme.typography.headlineSmall)
    }
}
