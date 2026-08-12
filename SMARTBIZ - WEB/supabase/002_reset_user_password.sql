-- 002_reset_user_password.sql
-- This function allows resetting a user's password securely on the server layer.
-- IMPORTANT: As instructed, this provides a "backend mechanism" without exposing service keys.
-- Please note: For true production authorization, you must ensure the user has established
-- their identity (e.g. via OTP/Email) prior to calling this, as email alone does not cryptographically prove identity.

CREATE OR REPLACE FUNCTION public.reset_user_password(
    target_email TEXT,
    new_password TEXT
)
RETURNS void
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
BEGIN
    -- Verify the user exists first (basic enumeration protection handled implicitly by returning nothing if not found, 
    -- but here we throw an error to satisfy frontend requirements of throwing if failed)
    IF NOT EXISTS (SELECT 1 FROM auth.users WHERE email = target_email) THEN
        RAISE EXCEPTION 'User not found';
    END IF;

    -- Update the password directly in the auth schema using the pgcrypto extension's crypt function
    UPDATE auth.users 
    SET encrypted_password = crypt(new_password, gen_salt('bf'))
    WHERE email = target_email;
END;
$$;
