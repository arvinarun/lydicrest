package com.lydicrest.app

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lydicrest.app.data.*

@Composable internal fun MuscleDeck(content:@Composable ColumnScope.()->Unit) {
    Column(Modifier.fillMaxWidth().padding(bottom=14.dp),verticalArrangement=Arrangement.spacedBy(10.dp),content=content)
}

@Composable internal fun MuscleCard(content:@Composable ColumnScope.()->Unit) {
    val shape=RoundedCornerShape(16.dp)
    Column(Modifier.fillMaxWidth().clip(shape).highGradient(130,0f to Color(0xff252d34),.68f to Color(0xff1d2125))
        .border(1.dp,Color(0xff364048),shape).padding(16.dp,15.dp),content=content)
}

@Composable internal fun MuscleTitle(name:String, trailing:@Composable ()->Unit) {
    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        Text(name,Modifier.weight(1f),style=type(17,23,FontWeight.Bold,-.595f),color=Ink)
        trailing()
    }
}

@Composable internal fun MuscleProgress(target:TargetCategory,done:Int) {
    MuscleTitle(target.displayLabel()) { Small(qty(done,target.goal),color=Color(0xffc1d9ea)) }
    ProgressIndicator(done,target.goal,Modifier.padding(top=2.dp,bottom=5.dp))
}

@Composable internal fun MuscleSummary(target:TargetCategory,done:Int,names:List<String>) {
    MuscleCard {
        MuscleProgress(target,done)
        names.forEach { name ->
            Row(Modifier.padding(top=6.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)) {
                Spacer(Modifier.size(4.dp).background(Color(0xff8198ab),RoundedCornerShape(50)))
                Text(name,style=type(14,20),color=Color(0xffc2ccd5))
            }
        }
    }
}

@Composable internal fun MuscleCheck(name:String, checked:Boolean, detail:String?=null, toggle:()->Unit) {
    val shape=RoundedCornerShape(14.dp)
    val style=when {
        detail==null -> Modifier
        checked -> Modifier.clip(shape).highGradient(105,0f to Color(0xff2c3945),1f to Color(0xff202830)).border(1.dp,Color(0xff465768),shape)
        else -> Modifier.background(Color(0xff1e2226),shape).border(1.dp,Color(0xff303941),shape)
    }
    Row(Modifier.fillMaxWidth().heightIn(min=48.dp).tap(toggle,checked=checked,radius=14)
        .then(style).padding(horizontal=if(detail==null) 0.dp else 14.dp,vertical=6.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
        val box=RoundedCornerShape(6.dp)
        Box(Modifier.size(18.dp).then(if(checked) Modifier.background(Color(0xffb0c9db),box)
            else Modifier.border(1.dp,Color(0xff7b91a2),box)),contentAlignment=Alignment.Center) {
            if(checked) Glyph(11,Color(0xff1d2d3a),Modifier.size(17.dp))
        }
        Text(name,Modifier.weight(1f),style=if(detail==null) type(14,20,FontWeight.SemiBold) else type(15,21,FontWeight.SemiBold),
            color=if(detail!=null && checked) Color(0xffedf5fb) else Color(0xffb9c9d7))
        if(detail!=null) Text(detail,style=type(12,17,FontWeight.Medium),color=Muted)
    }
}
