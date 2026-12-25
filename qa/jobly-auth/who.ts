import { supabaseServer } from "@/lib/supabase/server"
export async function GET(){
  const s=supabaseServer()
  const {data:{user}}=await s.auth.getUser()
  if(!user) return Response.json({}, {status:401})
  const {data,error}=await s.from("profiles").select("id")
  return Response.json({own:!error && data?.length===1 && data[0].id===user.id, id:user.id})
}