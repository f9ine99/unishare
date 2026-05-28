-- ============================================================
-- UniShare Supabase Database Schema — NEW PROJECTS ONLY
--
-- If you get: ERROR 42P07 relation "profiles" already exists
--   → Your database is already set up. Do NOT run this file.
--   → Run instead: supabase/migrations/001_posts_user_id_references_profiles.sql
--
-- Fresh empty project: run this entire file once in SQL Editor.
-- ============================================================

-- ============================================================
-- 1. PROFILES TABLE
-- Linked to auth.users; used for author display and onboarding.
-- ============================================================
CREATE TABLE public.profiles (
    id          UUID PRIMARY KEY REFERENCES auth.users(id) ON DELETE CASCADE,
    full_name   TEXT,
    username    TEXT UNIQUE CHECK (username IS NULL OR username ~ '^[a-z0-9._]{3,20}$'),
    university  TEXT,
    department  TEXT,
    created_at  TIMESTAMPTZ DEFAULT now()
);

ALTER TABLE public.profiles ENABLE ROW LEVEL SECURITY;

CREATE POLICY "Public profiles are viewable by everyone"
    ON public.profiles FOR SELECT
    USING (true);

CREATE POLICY "Users can insert their own profile"
    ON public.profiles FOR INSERT
    WITH CHECK (auth.uid() = id);

CREATE POLICY "Users can update their own profile"
    ON public.profiles FOR UPDATE
    USING (auth.uid() = id)
    WITH CHECK (auth.uid() = id);


-- ============================================================
-- 2. POSTS TABLE
-- user_id → profiles(id) so PostgREST can embed profiles(*) on feed queries.
-- ============================================================
CREATE TABLE public.posts (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id     UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    category    TEXT NOT NULL CHECK (category IN ('CAMPUS', 'ACADEMIC')),
    title       TEXT NOT NULL,
    content     TEXT NOT NULL,
    university  TEXT,
    department  TEXT,
    course          TEXT,
    resource_path   TEXT,
    resource_name   TEXT,
    resource_mime   TEXT,
    created_at      TIMESTAMPTZ DEFAULT now()
);

ALTER TABLE public.posts ENABLE ROW LEVEL SECURITY;

CREATE POLICY "Posts are viewable by authenticated users"
    ON public.posts FOR SELECT
    USING (auth.role() = 'authenticated');

CREATE POLICY "Users can insert their own posts"
    ON public.posts FOR INSERT
    WITH CHECK (auth.uid() = user_id);

CREATE POLICY "Users can update their own posts"
    ON public.posts FOR UPDATE
    USING (auth.uid() = user_id);

CREATE POLICY "Users can delete their own posts"
    ON public.posts FOR DELETE
    USING (auth.uid() = user_id);


-- ============================================================
-- 3. LIKES TABLE
-- ============================================================
CREATE TABLE public.likes (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id     UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    post_id     UUID NOT NULL REFERENCES public.posts(id) ON DELETE CASCADE,
    created_at  TIMESTAMPTZ DEFAULT now(),
    UNIQUE (user_id, post_id)
);

ALTER TABLE public.likes ENABLE ROW LEVEL SECURITY;

CREATE POLICY "Likes are viewable by authenticated users"
    ON public.likes FOR SELECT
    USING (auth.role() = 'authenticated');

CREATE POLICY "Users can insert their own likes"
    ON public.likes FOR INSERT
    WITH CHECK (auth.uid() = user_id);

CREATE POLICY "Users can delete their own likes"
    ON public.likes FOR DELETE
    USING (auth.uid() = user_id);


-- ============================================================
-- 4. SAVED POSTS (bookmarks)
-- ============================================================
CREATE TABLE public.saved_posts (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id     UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    post_id     UUID NOT NULL REFERENCES public.posts(id) ON DELETE CASCADE,
    created_at  TIMESTAMPTZ DEFAULT now(),
    UNIQUE (user_id, post_id)
);

ALTER TABLE public.saved_posts ENABLE ROW LEVEL SECURITY;

CREATE POLICY "Saved posts are viewable by owner"
    ON public.saved_posts FOR SELECT
    USING (auth.uid() = user_id);

CREATE POLICY "Users can save posts"
    ON public.saved_posts FOR INSERT
    WITH CHECK (auth.uid() = user_id);

CREATE POLICY "Users can unsave their saved posts"
    ON public.saved_posts FOR DELETE
    USING (auth.uid() = user_id);


-- ============================================================
-- 5. COMMENTS TABLE
-- ============================================================
CREATE TABLE public.comments (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    post_id     UUID NOT NULL REFERENCES public.posts(id) ON DELETE CASCADE,
    user_id     UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    content     TEXT NOT NULL CHECK (char_length(trim(content)) >= 2),
    created_at  TIMESTAMPTZ DEFAULT now()
);

ALTER TABLE public.comments ENABLE ROW LEVEL SECURITY;

CREATE POLICY "Comments are viewable by authenticated users"
    ON public.comments FOR SELECT
    USING (auth.role() = 'authenticated');

CREATE POLICY "Users can insert their own comments"
    ON public.comments FOR INSERT
    WITH CHECK (auth.uid() = user_id);

CREATE POLICY "Users can delete their own comments"
    ON public.comments FOR DELETE
    USING (auth.uid() = user_id);


-- ============================================================
-- 6. INDEXES (feed / profile / like lookups)
-- ============================================================
CREATE INDEX idx_posts_created_at ON public.posts (created_at DESC);
CREATE INDEX idx_posts_user_id ON public.posts (user_id);
CREATE INDEX idx_posts_category ON public.posts (category);
CREATE INDEX idx_posts_category_created ON public.posts (category, created_at DESC);
CREATE INDEX idx_likes_post_id ON public.likes (post_id);
CREATE INDEX idx_likes_user_post ON public.likes (user_id, post_id);
CREATE INDEX idx_saved_posts_user_id ON public.saved_posts (user_id);
CREATE INDEX idx_saved_posts_post_id ON public.saved_posts (post_id);
CREATE INDEX idx_comments_post_id ON public.comments (post_id);
CREATE INDEX idx_comments_post_created ON public.comments (post_id, created_at ASC);


-- ============================================================
-- 7. AUTO-CREATE PROFILE ON SIGNUP (optional but recommended)
-- Ensures every auth user has a profiles row for posts FK + feed embed.
-- RegisterActivity still upserts full_name; this covers edge cases.
-- ============================================================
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

-- ============================================================
-- 8. STORAGE: academic-resources bucket (see migrations/003)
-- ============================================================
INSERT INTO storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
VALUES (
    'academic-resources',
    'academic-resources',
    false,
    20971520,
    ARRAY[
        'application/pdf',
        'application/msword',
        'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
        'application/vnd.openxmlformats-officedocument.presentationml.presentation',
        'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet',
        'text/plain'
    ]
)
ON CONFLICT (id) DO NOTHING;
