import LandingPage from '@/app/landing-page'
import { createClient } from '@/lib/supabase/server'
import { getSupabaseConfig } from '@/lib/supabase/config'

export default async function Home() {
  let isAuthenticated = false
  if (getSupabaseConfig()) {
    try {
      const supabase = await createClient()
      const { data: { user } } = await supabase.auth.getUser()
      isAuthenticated = Boolean(user)
    } catch {
      isAuthenticated = false
    }
  }

  return <LandingPage isAuthenticated={isAuthenticated} />
}