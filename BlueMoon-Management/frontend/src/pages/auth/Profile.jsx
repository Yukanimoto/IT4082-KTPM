import {useState} from 'react';
import Input from '../../components/common/Input';
import useAuth from '../../hooks/useAuth';
import {updateProfile} from '../../services/authService';
import {errorText} from '../../services/api';
export default function Profile(){const {user,setUser}=useAuth();const [form,setForm]=useState({fullName:user.fullName,email:user.email,phone:user.phone||''}),[message,setMessage]=useState(''),[error,setError]=useState(''),[busy,setBusy]=useState(false);
 async function submit(e){e.preventDefault();setBusy(true);setError('');setMessage('');try{setUser(await updateProfile(form));setMessage('Đã cập nhật thông tin cá nhân.');}catch(e){setError(errorText(e));}finally{setBusy(false);}}
 return <><h1>Thông tin cá nhân</h1><form className="card p-4 form-card" onSubmit={submit}>{message&&<div className="alert alert-success">{message}</div>}{error&&<div className="alert alert-danger">{error}</div>}<Input label="Tên đăng nhập" value={user.username} disabled/>{[['fullName','Họ và tên','text'],['email','Email','email'],['phone','Số điện thoại','tel']].map(([key,label,type])=><Input key={key} label={label} type={type} required={key!=='phone'} value={form[key]} onChange={e=>setForm({...form,[key]:e.target.value})}/>)}<button className="btn btn-primary" disabled={busy}>Lưu thay đổi</button></form></>;
}
