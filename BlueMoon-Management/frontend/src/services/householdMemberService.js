import api from './api';
export const getHouseholds=()=>api.get('/household-members/households').then(r=>r.data);
export const getResidents=()=>api.get('/household-members/available-residents').then(r=>r.data);
export const getMembers=(householdId,keyword='')=>api.get('/household-members',{params:{householdId,keyword}}).then(r=>r.data);
export const addMember=data=>api.post('/household-members',data);
export const updateMember=(id,data)=>api.put(`/household-members/${id}`,data);
export const deleteMember=id=>api.delete(`/household-members/${id}`);
