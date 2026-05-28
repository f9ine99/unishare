-- Saved posts (bookmarks) per user
-- Run once in Supabase SQL Editor on existing databases.

CREATE TABLE IF NOT EXISTS public.saved_posts (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id     UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    post_id     UUID NOT NULL REFERENCES public.posts(id) ON DELETE CASCADE,
    created_at  TIMESTAMPTZ DEFAULT now(),
    UNIQUE (user_id, post_id)
);

ALTER TABLE public.saved_posts ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "Saved posts are viewable by owner" ON public.saved_posts;
CREATE POLICY "Saved posts are viewable by owner"
    ON public.saved_posts FOR SELECT
    USING (auth.uid() = user_id);

DROP POLICY IF EXISTS "Users can save posts" ON public.saved_posts;
CREATE POLICY "Users can save posts"
    ON public.saved_posts FOR INSERT
    WITH CHECK (auth.uid() = user_id);

DROP POLICY IF EXISTS "Users can unsave their saved posts" ON public.saved_posts;
CREATE POLICY "Users can unsave their saved posts"
    ON public.saved_posts FOR DELETE
    USING (auth.uid() = user_id);

CREATE INDEX IF NOT EXISTS idx_saved_posts_user_id ON public.saved_posts (user_id);
CREATE INDEX IF NOT EXISTS idx_saved_posts_post_id ON public.saved_posts (post_id);
