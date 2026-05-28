-- Add structured category to posts (CAMPUS | ACADEMIC)
-- Run once in Supabase SQL Editor on existing databases.

ALTER TABLE public.posts
    ADD COLUMN IF NOT EXISTS category TEXT;

UPDATE public.posts
SET category = 'CAMPUS'
WHERE category IS NULL;

ALTER TABLE public.posts
    ALTER COLUMN category SET NOT NULL;

ALTER TABLE public.posts
    DROP CONSTRAINT IF EXISTS posts_category_check;

ALTER TABLE public.posts
    ADD CONSTRAINT posts_category_check
    CHECK (category IN ('CAMPUS', 'ACADEMIC'));

CREATE INDEX IF NOT EXISTS idx_posts_category ON public.posts (category);
CREATE INDEX IF NOT EXISTS idx_posts_category_created ON public.posts (category, created_at DESC);
