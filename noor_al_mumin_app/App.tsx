import React, { useState } from 'react';
import { SafeAreaView, View, Text, ScrollView, TouchableOpacity, Image, StatusBar, Alert, Switch } from 'react-native';
import { LinearGradient } from 'expo-linear-gradient';
import * as DocumentPicker from 'expo-document-picker';
import * as Location from 'expo-location';
import { useEffect } from 'react';

const C = { bg:'#061B13', panel:'#0E2D20', panel2:'#143A2A', gold:'#DDBB70', gold2:'#A98542', cream:'#F5EEDC', muted:'#A9B9A8', line:'#31513C' };
const prayerNames = ['الفجر','الشروق','الظهر','العصر','المغرب','العشاء'];
const intervals = ['كل دقيقة','٥ دقائق','١٠ دقائق','١٥ دقيقة','٣٠ دقيقة','ساعة'];

type Props = { children: React.ReactNode; style?: any };
function Panel({children,style}:Props){ return <View style={[{backgroundColor:C.panel,borderColor:C.line,borderWidth:1,borderRadius:20,padding:16,marginBottom:14},style]}>{children}</View> }
function Heading({children}:Props){ return <Text style={{color:C.cream,fontSize:19,fontWeight:'800',marginBottom:11}}>{children}</Text> }
function Action({label,onPress,active=false}:any){ return <TouchableOpacity onPress={onPress} style={{paddingVertical:11,paddingHorizontal:14,borderRadius:13,backgroundColor:active?C.gold2:C.panel2,borderWidth:1,borderColor:active?C.gold:C.line,margin:4}}><Text style={{color:C.cream,fontWeight:'700'}}>{label}</Text></TouchableOpacity> }

export default function App(){
 const [tab,setTab]=useState('الرئيسية');
 const [interval,setInterval]=useState('١٥ دقيقة');
 const [reminder,setReminder]=useState(false);
 const [preQuran,setPreQuran]=useState(true);
 const [quiet,setQuiet]=useState(true);
 const [city,setCity]=useState('جارٍ تحديد الموقع...');
 const [locationStatus,setLocationStatus]=useState('لم يتم التحقق من الموقع بعد');
 const [coords,setCoords]=useState('');
 const [locating,setLocating]=useState(false);
 const [adhanFile,setAdhanFile]=useState('لم يتم اختيار ملف');
 const [quranFile,setQuranFile]=useState('لم يتم اختيار ملف');
 const [zikrFile,setZikrFile]=useState('لم يتم اختيار ملف');
 const tabs=[['الرئيسية','⌂'],['القرآن','۞'],['التذكير','◉'],['الإعدادات','⚙']];
 const detectLocation=async()=>{
   setLocating(true); setLocationStatus('جارٍ طلب إذن الموقع والحصول على إحداثيات GPS...');
   try {
     const perm=await Location.requestForegroundPermissionsAsync();
     if(perm.status!=='granted'){setCity('غير محددة');setLocationStatus('إذن الموقع مرفوض. يمكنك تفعيله من إعدادات الهاتف أو اختيار المدينة يدوياً.');return;}
     const pos=await Location.getCurrentPositionAsync({accuracy:Location.Accuracy.Highest});
     setCoords(`${pos.coords.latitude.toFixed(5)}, ${pos.coords.longitude.toFixed(5)}`);
     const places=await Location.reverseGeocodeAsync({latitude:pos.coords.latitude,longitude:pos.coords.longitude});
     const place=places?.[0]; const label=[place?.district,place?.city,place?.region,place?.country].filter(Boolean).filter((v,i,a)=>a.indexOf(v)===i).join('، ');
     setCity(label||'تم تحديد الإحداثيات');
     setLocationStatus(`دقة GPS المقدّرة: ±${Math.round(pos.coords.accuracy||0)} متر. الدقة تتغير حسب الجهاز والبيئة.`);
   } catch(e){setCity('تعذر تحديد الموقع');setLocationStatus('لم نتمكن من الحصول على GPS. تحقق من تشغيل خدمات الموقع وحاول مرة أخرى.');}
   finally{setLocating(false);}
 };
 useEffect(()=>{detectLocation();},[]);
 const chooseFile=async (kind:string)=>{
   try { const r=await DocumentPicker.getDocumentAsync({type:['audio/*'],copyToCacheDirectory:true});
     if(!r.canceled && r.assets?.[0]?.name){ const n=r.assets[0].name; if(kind==='adhan')setAdhanFile(n); else if(kind==='quran')setQuranFile(n); else setZikrFile(n); Alert.alert('تم اختيار الملف',n+'\nسيتم تفعيل تشغيله في مرحلة ربط الصوت.'); }
   } catch { Alert.alert('تعذر فتح الملفات','حاول مرة أخرى.'); }
 };
 const selectCity=()=>{ const cities=['البصرة','بغداد','النجف','كربلاء','مدينة أخرى']; let i=cities.indexOf(city); setCity(cities[(i+1)%cities.length]); };
 const nav=(name:string)=>setTab(name);
 return <LinearGradient colors={[C.bg,'#0A261A','#061910']} style={{flex:1}}><SafeAreaView style={{flex:1}}><StatusBar barStyle="light-content"/>
 <ScrollView contentContainerStyle={{padding:18,paddingBottom:26}}>
  <View style={{flexDirection:'row',alignItems:'center',justifyContent:'space-between',marginBottom:18}}>
   <View style={{flex:1}}><Text style={{color:C.gold,fontSize:27,fontWeight:'900'}}>نور المؤمن</Text><Text style={{color:C.muted,fontSize:12,marginTop:3}}>نورٌ يرافق صلاتك وذكرك</Text></View>
   <Image source={require('./assets/noor-logo.png')} style={{width:76,height:76,borderRadius:17,borderWidth:1,borderColor:C.gold}}/>
  </View>
  {tab==='الرئيسية' && <>
   <Panel style={{alignItems:'center',paddingVertical:22,borderColor:C.gold2}}>
    <Text style={{color:C.muted,fontSize:13}}>أهلاً بك في نور المؤمن</Text>
    <Text style={{color:C.cream,fontSize:25,fontWeight:'800',marginTop:8}}>مواقيت الصلاة</Text>
    <Text style={{color:C.gold,fontSize:14,marginTop:8}}>المدينة: {city}</Text>
    <TouchableOpacity onPress={detectLocation} disabled={locating} style={{marginTop:12,paddingVertical:10,paddingHorizontal:16,borderRadius:12,backgroundColor:C.panel2}}><Text style={{color:C.cream}}>{locating?'جارٍ تحديد الموقع...':'⌖ تحديث موقعي تلقائياً'}</Text></TouchableOpacity>
    <Text style={{color:C.muted,fontSize:11,marginTop:8,textAlign:'center'}}>{locationStatus}</Text>
    {!!coords && <Text style={{color:C.muted,fontSize:10,marginTop:4}}>الإحداثيات: {coords}</Text>}
    <View style={{height:1,backgroundColor:C.line,alignSelf:'stretch',marginVertical:17}}/>
    <Text style={{color:C.gold,fontSize:13}}>الصلاة القادمة</Text><Text style={{color:C.cream,fontSize:22,fontWeight:'800',marginTop:5}}>سيظهر وقتها بعد ضبط المواقيت</Text>
   </Panel>
   <Heading>جدول الصلوات</Heading>
   <View style={{flexDirection:'row',flexWrap:'wrap',justifyContent:'space-between'}}>{prayerNames.map((p,i)=><View key={p} style={{width:'31.5%',backgroundColor:C.panel,borderColor:C.line,borderWidth:1,borderRadius:16,padding:13,marginBottom:9}}><Text style={{color:C.muted,fontSize:13}}>{p}</Text><Text style={{color:C.gold,fontSize:19,fontWeight:'800',marginTop:7}}>—:—</Text></View>)}</View>
   <Panel><Text style={{color:C.gold,fontSize:17,fontWeight:'800'}}>القرآن قبل الأذان</Text><Text style={{color:C.cream,lineHeight:24,marginTop:8}}>تشغيل تلاوة قرآنية قبل دخول وقت الصلاة، ثم الانتقال إلى الأذان.</Text><View style={{flexDirection:'row',alignItems:'center',justifyContent:'space-between',marginTop:12}}><Text style={{color:C.muted}}>تفعيل الميزة في الإعدادات</Text><Switch value={preQuran} onValueChange={setPreQuran} trackColor={{true:C.gold2,false:'#46554A'}} thumbColor={C.cream}/></View></Panel>
   <Text style={{color:C.muted,fontSize:12,lineHeight:20}}>تنبيه: هذه معاينة تصميم. المواقيت غير محمّلة بعد، ولن يصدر أذان تلقائي في هذه النسخة.</Text>
  </>}
  {tab==='القرآن' && <>
   <Heading>القرآن الكريم</Heading>
   <Panel><Text style={{color:C.gold,fontSize:22,fontWeight:'900'}}>وَرَتِّلِ الْقُرْآنَ تَرْتِيلًا</Text><Text style={{color:C.muted,marginTop:8}}>مكتبة التلاوات — واجهة تجريبية</Text>
    {['الفاتحة','يس','الرحمن','الملك','الواقعة','آية الكرسي'].map((s,i)=><View key={s} style={{paddingVertical:14,borderBottomWidth:i===5?0:1,borderColor:C.line,flexDirection:'row',justifyContent:'space-between'}}><Text style={{color:C.cream,fontSize:16}}>{s}</Text><Text style={{color:C.gold}}>◀</Text></View>)}
   </Panel>
   <Panel><Text style={{color:C.cream,fontWeight:'800',fontSize:16}}>ملف تلاوة من جهازك</Text><Text style={{color:C.muted,marginTop:7,fontSize:12}}>{quranFile}</Text><Action label="اختيار ملف صوتي" onPress={()=>chooseFile('quran')}/></Panel>
  </>}
  {tab==='التذكير' && <>
   <Heading>الصلاة على محمد وآل محمد</Heading>
   <Panel><Text style={{color:C.gold,fontSize:20,fontWeight:'900'}}>اللهم صلِّ على محمد وآل محمد</Text><Text style={{color:C.muted,marginTop:9,lineHeight:22}}>تذكير صوتي تختار له الفاصل والعبارة والتسجيل.</Text>
    <Text style={{color:C.cream,fontWeight:'700',marginTop:18}}>فترة التكرار</Text><View style={{flexDirection:'row',flexWrap:'wrap',marginTop:6}}>{intervals.map(x=><Action key={x} label={x} active={interval===x} onPress={()=>setInterval(x)}/>)}</View>
    <Text style={{color:C.muted,marginTop:9}}>الفاصل المختار: {interval}</Text>
    <View style={{height:1,backgroundColor:C.line,marginVertical:15}}/>
    <View style={{flexDirection:'row',alignItems:'center',justifyContent:'space-between'}}><Text style={{color:C.cream,fontWeight:'700'}}>تشغيل التذكير</Text><Switch value={reminder} onValueChange={setReminder} trackColor={{true:C.gold2,false:'#46554A'}} thumbColor={C.cream}/></View>
    <Text style={{color:C.muted,fontSize:12,marginTop:7}}>حالة الواجهة: {reminder?'مفعّل في المعاينة':'متوقف'}</Text>
   </Panel>
   <Panel><Text style={{color:C.cream,fontWeight:'800'}}>الصوت المخصص</Text><Text style={{color:C.muted,fontSize:12,marginTop:7}}>{zikrFile}</Text><Action label="استيراد تسجيل من الهاتف" onPress={()=>chooseFile('zikr')}/></Panel>
   <Panel><View style={{flexDirection:'row',alignItems:'center',justifyContent:'space-between'}}><Text style={{color:C.cream}}>إيقاف التذكير أثناء الهدوء</Text><Switch value={quiet} onValueChange={setQuiet} trackColor={{true:C.gold2,false:'#46554A'}} thumbColor={C.cream}/></View></Panel>
   <Text style={{color:C.muted,fontSize:12,lineHeight:20}}>ملاحظة: التبديلات هنا تحفظ حالة المعاينة فقط؛ الجدولة الصوتية بالخلفية تحتاج تنفيذ النظام واختبارها على الهاتف.</Text>
  </>}
  {tab==='الإعدادات' && <>
   <Heading>الإعدادات</Heading>
   <Panel><Text style={{color:C.gold,fontSize:18,fontWeight:'900'}}>مواقيت الصلاة الشرعية</Text><Text style={{color:C.cream,marginTop:8}}>المرجع المطلوب: السيد علي السيستاني</Text><Text style={{color:C.muted,fontSize:12,marginTop:6}}>سيتم ربط طريقة الحساب/الجداول والتحقق منها قبل اعتماد أي وقت.</Text><Action label={locating?'جارٍ تحديد الموقع...':'إعادة تحديد موقعي عبر GPS'} onPress={detectLocation}/><Text style={{color:C.muted,fontSize:12,marginTop:8}}>{city} — {locationStatus}</Text>{!!coords && <Text style={{color:C.muted,fontSize:11,marginTop:4}}>الإحداثيات: {coords}</Text>}</Panel>
   <Panel><Text style={{color:C.gold,fontSize:18,fontWeight:'900'}}>صوت الأذان</Text><Text style={{color:C.muted,fontSize:12,marginTop:7}}>{adhanFile}</Text><Action label="اختيار صوت أذان من الجهاز" onPress={()=>chooseFile('adhan')}/></Panel>
   <Panel><Text style={{color:C.gold,fontSize:18,fontWeight:'900'}}>خيارات التطبيق</Text>{['التاريخ الهجري والميلادي','التنبيهات والإشعارات','مظهر التطبيق','حول نور المؤمن'].map((x,i)=><View key={x} style={{paddingVertical:14,borderBottomWidth:i===3?0:1,borderColor:C.line}}><Text style={{color:C.cream,fontSize:15}}>{x}　›</Text></View>)}</Panel>
   <Text style={{color:C.muted,fontSize:12,lineHeight:20}}>لم يتم بعد اعتماد مواقيت حقيقية أو جدولة الأذان. سيتم إظهارها بعد اكتمال مصدر المواقيت والتحقق من التوقيت المحلي.</Text>
  </>}
 </ScrollView>
 <View style={{flexDirection:'row',backgroundColor:'#04130E',borderTopWidth:1,borderColor:C.line,paddingTop:9,paddingBottom:7}}>{tabs.map(([name,ico])=><TouchableOpacity key={name} onPress={()=>nav(name)} style={{flex:1,alignItems:'center',padding:5}}><Text style={{fontSize:20,color:tab===name?C.gold:C.muted}}>{ico}</Text><Text style={{fontSize:11,marginTop:3,color:tab===name?C.gold:C.muted,fontWeight:tab===name?'800':'500'}}>{name}</Text></TouchableOpacity>)}</View>
 </SafeAreaView></LinearGradient>
}
