-- Add unique username handle to profiles
-- Run once in Supabase SQL Editor on existing databases.

ALTER TABLE public.profiles
    ADD COLUMN IF NOT EXISTS username TEXT;

-- Normalize existing values
UPDATE public.profiles
SET username = lower(username)
WHERE username IS NOT NULL;

ALTER TABLE public.profiles
    DROP CONSTRAINT IF EXISTS profiles_username_format_check;

ALTER TABLE public.profiles
    ADD CONSTRAINT profiles_username_format_check
    CHECK (
        username IS NULL OR
        username ~ '^[a-z0-9._]{3,20}$'
    );

CREATE UNIQUE INDEX IF NOT EXISTS idx_profiles_username_unique
    ON public.profiles (username)
    WHERE username IS NOT NULL;
