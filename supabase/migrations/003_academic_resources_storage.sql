-- Academic file attachments (PDF, DOCX, etc.) via Supabase Storage
-- Run after 002_add_post_category.sql

-- ============================================================
-- 1. POSTS: resource metadata columns
-- ============================================================
ALTER TABLE public.posts
    ADD COLUMN IF NOT EXISTS resource_path TEXT;

ALTER TABLE public.posts
    ADD COLUMN IF NOT EXISTS resource_name TEXT;

ALTER TABLE public.posts
    ADD COLUMN IF NOT EXISTS resource_mime TEXT;

-- ============================================================
-- 2. STORAGE BUCKET (private — authenticated read)
-- Create bucket in Dashboard → Storage if this INSERT fails.
-- ============================================================
INSERT INTO storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
VALUES (
    'academic-resources',
    'academic-resources',
    false,
    20971520, -- 20 MB
    ARRAY[
        'application/pdf',
        'application/msword',
        'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
        'application/vnd.openxmlformats-officedocument.presentationml.presentation',
        'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet',
        'text/plain'
    ]
)
ON CONFLICT (id) DO UPDATE SET
    file_size_limit = EXCLUDED.file_size_limit,
    allowed_mime_types = EXCLUDED.allowed_mime_types;

-- ============================================================
-- 3. STORAGE POLICIES
-- Path layout: {user_id}/{uuid}_{filename}
-- ============================================================
DROP POLICY IF EXISTS "Academic resources: authenticated read" ON storage.objects;
CREATE POLICY "Academic resources: authenticated read"
    ON storage.objects FOR SELECT
    TO authenticated
    USING (bucket_id = 'academic-resources');

DROP POLICY IF EXISTS "Academic resources: owner upload" ON storage.objects;
CREATE POLICY "Academic resources: owner upload"
    ON storage.objects FOR INSERT
    TO authenticated
    WITH CHECK (
        bucket_id = 'academic-resources'
        AND (storage.foldername(name))[1] = auth.uid()::text
    );

DROP POLICY IF EXISTS "Academic resources: owner delete" ON storage.objects;
CREATE POLICY "Academic resources: owner delete"
    ON storage.objects FOR DELETE
    TO authenticated
    USING (
        bucket_id = 'academic-resources'
        AND (storage.foldername(name))[1] = auth.uid()::text
    );
