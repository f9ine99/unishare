# UniShare — Supabase

## Already have tables? (`profiles already exists`)

**Do not run** [`schema.sql`](../schema.sql) — that is only for an empty project.

Run this upgrade script instead (copy/paste into SQL Editor):

1. [`migrations/001_posts_user_id_references_profiles.sql`](migrations/001_posts_user_id_references_profiles.sql)
2. [`migrations/002_add_post_category.sql`](migrations/002_add_post_category.sql)
3. [`migrations/003_academic_resources_storage.sql`](migrations/003_academic_resources_storage.sql)

Both are safe to run more than once (where noted in each file).

### Academic file uploads

- Bucket: `academic-resources` (private, 20 MB max)
- Allowed: PDF, DOC/DOCX, PPT/PPTX, XLS/XLSX, TXT
- Path format: `{user_id}/{uuid}_{filename}`
- Posts store: `resource_path`, `resource_name`, `resource_mime`

## Brand-new empty database

Run once:

[`schema.sql`](../schema.sql)

## After either script

Reload PostgREST schema: **Project Settings → API → Reload** (or wait ~1 min).

Then reload the API schema in **Settings → API** if author names still do not appear on posts.

## Verify embed

As an authenticated user, this should return `profiles` with `full_name`:

```http
GET /rest/v1/posts?select=*,profiles!posts_user_id_fkey(*),likes(user_id)&limit=1
Authorization: Bearer <access_token>
apikey: <anon_key>
```
