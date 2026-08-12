-- Supabase RPC function for updating user password directly by email
-- This function allows authorized password reset by email address using PostgreSQL pgcrypto

CREATE OR REPLACE FUNCTION public.update_user_password_by_email(
    target_email TEXT,
    new_password TEXT
)
RETURNS BOOLEAN
LANGUAGE plpgsql
SECURITY DEFINER
AS $$
DECLARE
    user_found BOOLEAN;
BEGIN
    -- Check if target user exists in auth.users table
    SELECT EXISTS (
        SELECT 1 FROM auth.users WHERE lower(email) = lower(target_email)
    ) INTO user_found;

    IF NOT user_found THEN
        RETURN FALSE;
    END IF;

    -- Update encrypted_password in auth.users using pgcrypto crypt()
    UPDATE auth.users
    SET encrypted_password = crypt(new_password, gen_salt('bf')),
        updated_at = NOW()
    WHERE lower(email) = lower(target_email);

    RETURN TRUE;
END;
$$;

GRANT EXECUTE ON FUNCTION public.update_user_password_by_email(TEXT, TEXT) TO anon, authenticated, service_role;
