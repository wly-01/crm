// Business timestamps without an offset are already Beijing wall time.
// Explicit UTC/offset timestamps and Date instances are converted to Asia/Shanghai.
const zone = new Intl.DateTimeFormat('en-CA', {timeZone:'Asia/Shanghai',year:'numeric',month:'2-digit',day:'2-digit',hour:'2-digit',minute:'2-digit',second:'2-digit',hourCycle:'h23'})
function instant(value){const d=value instanceof Date?value:new Date(value);if(!Number.isFinite(d.getTime()))return null;const p=Object.fromEntries(zone.formatToParts(d).map(x=>[x.type,x.value]));return `${p.year}-${p.month}-${p.day} ${p.hour}:${p.minute}:${p.second}`}
function normalized(value){
 if(value==null||value==='')return null
 if(value instanceof Date||typeof value==='number')return instant(value)
 if(typeof value!=='string')return null
 const text=value.trim(),m=text.match(/^(\d{4})-(\d{2})-(\d{2})(?:[T ](\d{2}):(\d{2})(?::(\d{2})(?:\.\d+)?)?(Z|[+-]\d{2}:?\d{2})?)?$/i)
 if(!m)return null
 const [year,month,day]=m.slice(1,4).map(Number),lastDay=[31,(year%4===0&&(year%100!==0||year%400===0))?29:28,31,30,31,30,31,31,30,31,30,31][month-1]
 if(month<1||month>12||day<1||day>lastDay||Number(m[4]||0)>23||Number(m[5]||0)>59||Number(m[6]||0)>59)return null
 const date=`${m[1]}-${m[2]}-${m[3]}`
 if(!m[4])return date
 const time=`${m[4]}:${m[5]}:${m[6]||'00'}`
 if(m[7])return instant(`${date}T${time}${m[7].toUpperCase()}`)
 return `${date} ${time}`
}
export const formatDateTime=(value,empty='—')=>normalized(value)||empty
export const formatDate=(value,empty='—')=>normalized(value)?.slice(0,10)||empty
export const dateTimeCell=(_row,_column,value)=>formatDateTime(value)
export const dateCell=(_row,_column,value)=>formatDate(value)
