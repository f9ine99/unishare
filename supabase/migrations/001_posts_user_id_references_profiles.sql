-- ============================================================
-- UniShare — upgrade existing database (safe to re-run)
--
-- Use this when tables already exist (you already ran the original schema).
-- Do NOT run ../schema.sql on an existing project.
-- ============================================================

-- 1. Backfill profiles for any post author missing a row
INSERT INTO public.profiles (id, full_name)
SELECT DISTINCT p.user_id, ''
FROM public.posts p
WHERE NOT EXISTS (
    SELECT 1 FROM public.profiles pr WHERE pr.id = p.user_id
);

-- 2. Point posts.user_id at profiles(id) if it still references auth.users
DO $$
DECLARE
    con_name   text;
    ref_table  text;
BEGIN
    SELECT c.conname, ref.relname
    INTO con_name, ref_table
    FROM pg_constraint c
    JOIN pg_class rel ON rel.oid = c.conrelid
    JOIN pg_namespace nsp ON nsp.oid = rel.relnamespace
    JOIN pg_attribute att ON att.attrelid = c.conrelid AND att.attnum = ANY (c.conkey)
    JOIN pg_class ref ON ref.oid = c.confrelid
    WHERE nsp.nspname = 'public'
      AND rel.relname = 'posts'
      AND c.contype = 'f'
      AND att.attname = 'user_id'
    LIMIT 1;

    IF ref_table = 'profiles' THEN
        RAISE NOTICE 'posts.user_id already references profiles — FK step skipped';
        RETURN;
    END IF;

    IF con_name IS NOT NULL THEN
        EXECUTE format('ALTER TABLE public.posts DROP CONSTRAINT %I', con_name);
    END IF;

    ALTER TABLE public.posts
        ADD CONSTRAINT posts_user_id_fkey
        FOREIGN KEY (user_id) REFERENCES public.profiles(id) ON DELETE CASCADE;

    RAISE NOTICE 'Updated posts.user_id FK to reference profiles(id)';
END $$;

-- 3. Indexes (idempotent)
CREATE INDEX IF NOT EXISTS idx_posts_created_at ON public.posts (created_at DESC);
CREATE INDEX IF NOT EXISTS idx_posts_user_id ON public.posts (user_id);
CREATE INDEX IF NOT EXISTS idx_likes_post_id ON public.likes (post_id);
CREATE INDEX IF NOT EXISTS idx_likes_user_post ON public.likes (user_id, post_id);

-- 4. Auto-profile on signup (idempotent)
CREATE OR REPLACE FUNCTION public.handle_new_user()
RETURNS trigger
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
BEGIN
    INSERT INTO public.profiles (id, full_name)
    VALUES (
        NEW.id,
        COALESCE(NEW.raw_user_meta_data->>'full_name', '')
    )
    ON CONFLICT (id) DO NOTHING;
    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS on_auth_user_created ON auth.users;
CREATE TRIGGER on_auth_user_created
    AFTER INSERT ON auth.users
    FOR EACH ROW
    EXECUTE FUNCTION public.handle_new_user();
