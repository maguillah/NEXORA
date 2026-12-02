-- ============================================================================
-- NEXORA - Migração 0001: Estrutura Principal do Banco de Dados
-- Projeto Supabase alvo: https://ufqiintjtmpggiijzhns.supabase.co
-- ============================================================================

CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- ----------------------------------------------------------------------------
-- 1. Perfis de Usuários e Criadores
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.profiles (
    id UUID PRIMARY KEY REFERENCES auth.users(id) ON DELETE CASCADE,
    username TEXT NOT NULL UNIQUE,
    display_name TEXT NOT NULL,
    bio TEXT NOT NULL DEFAULT '',
    avatar_url TEXT,
    banner_url TEXT,
    is_creator BOOLEAN NOT NULL DEFAULT TRUE,
    is_verified BOOLEAN NOT NULL DEFAULT FALSE,
    followers_count INTEGER NOT NULL DEFAULT 0 CHECK (followers_count >= 0),
    following_count INTEGER NOT NULL DEFAULT 0 CHECK (following_count >= 0),
    likes_received_count INTEGER NOT NULL DEFAULT 0 CHECK (likes_received_count >= 0),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_profiles_username ON public.profiles (username);

-- ----------------------------------------------------------------------------
-- 2. Séries, Doramas, Histórias e Originais NEXORA
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.series (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    creator_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    title TEXT NOT NULL,
    synopsis TEXT NOT NULL DEFAULT '',
    cover_url TEXT,
    banner_url TEXT,
    genre TEXT NOT NULL DEFAULT 'Drama',
    format_type TEXT NOT NULL DEFAULT 'Série'
        CHECK (format_type IN ('Série', 'Dorama', 'História', 'Original')),
    is_original BOOLEAN NOT NULL DEFAULT FALSE,
    total_episodes INTEGER NOT NULL DEFAULT 0 CHECK (total_episodes >= 0),
    views_count INTEGER NOT NULL DEFAULT 0 CHECK (views_count >= 0),
    status TEXT NOT NULL DEFAULT 'published'
        CHECK (status IN ('published', 'draft', 'removed')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_series_creator ON public.series (creator_id);
CREATE INDEX IF NOT EXISTS idx_series_original ON public.series (is_original, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_series_format ON public.series (format_type, created_at DESC);

-- ----------------------------------------------------------------------------
-- 3. Episódios das Séries Verticais
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.episodes (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    series_id UUID NOT NULL REFERENCES public.series(id) ON DELETE CASCADE,
    episode_number INTEGER NOT NULL CHECK (episode_number >= 1),
    title TEXT NOT NULL,
    description TEXT NOT NULL DEFAULT '',
    video_url TEXT NOT NULL,
    thumbnail_url TEXT,
    duration_seconds INTEGER NOT NULL DEFAULT 0 CHECK (duration_seconds >= 0),
    size_bytes BIGINT NOT NULL DEFAULT 0 CHECK (size_bytes >= 0),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (series_id, episode_number)
);

CREATE INDEX IF NOT EXISTS idx_episodes_series_order ON public.episodes (series_id, episode_number ASC);

-- ----------------------------------------------------------------------------
-- 4. Vídeos Curtos do Feed
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.videos (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    creator_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    title TEXT NOT NULL,
    caption TEXT NOT NULL DEFAULT '',
    video_url TEXT NOT NULL,
    cover_url TEXT,
    category TEXT NOT NULL DEFAULT 'Entretenimento',
    hashtags TEXT[] NOT NULL DEFAULT '{}',
    duration_seconds INTEGER NOT NULL DEFAULT 0 CHECK (duration_seconds >= 0),
    size_bytes BIGINT NOT NULL DEFAULT 0 CHECK (size_bytes >= 0),
    is_original BOOLEAN NOT NULL DEFAULT FALSE,
    likes_count INTEGER NOT NULL DEFAULT 0 CHECK (likes_count >= 0),
    comments_count INTEGER NOT NULL DEFAULT 0 CHECK (comments_count >= 0),
    favorites_count INTEGER NOT NULL DEFAULT 0 CHECK (favorites_count >= 0),
    views_count INTEGER NOT NULL DEFAULT 0 CHECK (views_count >= 0),
    status TEXT NOT NULL DEFAULT 'published'
        CHECK (status IN ('published', 'hidden', 'removed')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_videos_created ON public.videos (created_at DESC);
CREATE INDEX IF NOT EXISTS idx_videos_creator ON public.videos (creator_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_videos_category ON public.videos (category, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_videos_trending ON public.videos (views_count DESC, likes_count DESC);
CREATE INDEX IF NOT EXISTS idx_videos_hashtags ON public.videos USING GIN (hashtags);

-- ----------------------------------------------------------------------------
-- 5. Curtidas
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.likes (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    video_id UUID NOT NULL REFERENCES public.videos(id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (user_id, video_id)
);

CREATE INDEX IF NOT EXISTS idx_likes_video ON public.likes (video_id);
CREATE INDEX IF NOT EXISTS idx_likes_user ON public.likes (user_id);

-- ----------------------------------------------------------------------------
-- 6. Comentários
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.comments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    video_id UUID NOT NULL REFERENCES public.videos(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    content TEXT NOT NULL CHECK (char_length(trim(content)) BETWEEN 1 AND 500),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_comments_video ON public.comments (video_id, created_at DESC);

-- ----------------------------------------------------------------------------
-- 7. Seguidores
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.followers (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    follower_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    following_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (follower_id, following_id),
    CHECK (follower_id <> following_id)
);

CREATE INDEX IF NOT EXISTS idx_followers_follower ON public.followers (follower_id);
CREATE INDEX IF NOT EXISTS idx_followers_following ON public.followers (following_id);

-- ----------------------------------------------------------------------------
-- 8. Favoritos (Vídeos ou Séries)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.favorites (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    video_id UUID REFERENCES public.videos(id) ON DELETE CASCADE,
    series_id UUID REFERENCES public.series(id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CHECK ((video_id IS NOT NULL) <> (series_id IS NOT NULL)),
    UNIQUE (user_id, video_id),
    UNIQUE (user_id, series_id)
);

CREATE INDEX IF NOT EXISTS idx_favorites_user ON public.favorites (user_id, created_at DESC);

-- ----------------------------------------------------------------------------
-- 9. Histórico de Visualização & Continuar Assistindo
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.watch_history (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    video_id UUID REFERENCES public.videos(id) ON DELETE CASCADE,
    series_id UUID REFERENCES public.series(id) ON DELETE CASCADE,
    episode_id UUID REFERENCES public.episodes(id) ON DELETE CASCADE,
    progress_ms BIGINT NOT NULL DEFAULT 0 CHECK (progress_ms >= 0),
    duration_ms BIGINT NOT NULL DEFAULT 0 CHECK (duration_ms >= 0),
    completed BOOLEAN NOT NULL DEFAULT FALSE,
    last_watched_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (user_id, video_id),
    UNIQUE (user_id, episode_id)
);

CREATE INDEX IF NOT EXISTS idx_watch_history_user_recent ON public.watch_history (user_id, last_watched_at DESC);

-- ----------------------------------------------------------------------------
-- 10. Notificações
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.notifications (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    actor_id UUID REFERENCES public.profiles(id) ON DELETE SET NULL,
    type TEXT NOT NULL CHECK (type IN ('like', 'comment', 'follow', 'new_episode', 'system')),
    reference_id UUID,
    message TEXT NOT NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_notifications_user ON public.notifications (user_id, created_at DESC);

-- ----------------------------------------------------------------------------
-- 11. Denúncias e Moderação
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.reports (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    reporter_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    target_type TEXT NOT NULL CHECK (target_type IN ('video', 'comment', 'profile', 'series')),
    target_id UUID NOT NULL,
    reason TEXT NOT NULL CHECK (char_length(trim(reason)) >= 3),
    details TEXT NOT NULL DEFAULT '',
    status TEXT NOT NULL DEFAULT 'pending'
        CHECK (status IN ('pending', 'reviewed', 'resolved', 'dismissed')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_reports_reporter ON public.reports (reporter_id, created_at DESC);

-- ----------------------------------------------------------------------------
-- 12. Usuários Bloqueados
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.blocked_users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    blocker_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    blocked_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (blocker_id, blocked_id),
    CHECK (blocker_id <> blocked_id)
);

CREATE INDEX IF NOT EXISTS idx_blocked_users_blocker ON public.blocked_users (blocker_id);

-- ============================================================================
-- Funções e Triggers Automáticos
-- ============================================================================

-- Criação automática de perfil ao cadastrar no Supabase Auth
CREATE OR REPLACE FUNCTION public.handle_new_user()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    base_username TEXT;
    safe_display TEXT;
BEGIN
    base_username := COALESCE(
        NULLIF(trim(NEW.raw_user_meta_data ->> 'username'), ''),
        split_part(NEW.email, '@', 1) || '_' || substr(NEW.id::TEXT, 1, 6)
    );
    safe_display := COALESCE(
        NULLIF(trim(NEW.raw_user_meta_data ->> 'display_name'), ''),
        split_part(NEW.email, '@', 1)
    );

    INSERT INTO public.profiles (id, username, display_name)
    VALUES (NEW.id, lower(regexp_replace(base_username, '[^a-zA-Z0-9_]', '_', 'g')), safe_display)
    ON CONFLICT (id) DO NOTHING;

    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS on_auth_user_created ON auth.users;
CREATE TRIGGER on_auth_user_created
AFTER INSERT ON auth.users
FOR EACH ROW EXECUTE FUNCTION public.handle_new_user();

-- Contadores de Curtidas + Notificação
CREATE OR REPLACE FUNCTION public.handle_like_change()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_creator UUID;
    v_title TEXT;
BEGIN
    IF TG_OP = 'INSERT' THEN
        UPDATE public.videos SET likes_count = likes_count + 1 WHERE id = NEW.video_id
        RETURNING creator_id, title INTO v_creator, v_title;

        IF v_creator IS NOT NULL THEN
            UPDATE public.profiles SET likes_received_count = likes_received_count + 1 WHERE id = v_creator;
            IF v_creator <> NEW.user_id THEN
                INSERT INTO public.notifications (user_id, actor_id, type, reference_id, message)
                VALUES (v_creator, NEW.user_id, 'like', NEW.video_id, 'curtiu seu vídeo "' || left(v_title, 40) || '"');
            END IF;
        END IF;
        RETURN NEW;
    ELSIF TG_OP = 'DELETE' THEN
        UPDATE public.videos SET likes_count = GREATEST(0, likes_count - 1) WHERE id = OLD.video_id
        RETURNING creator_id INTO v_creator;
        IF v_creator IS NOT NULL THEN
            UPDATE public.profiles SET likes_received_count = GREATEST(0, likes_received_count - 1) WHERE id = v_creator;
        END IF;
        RETURN OLD;
    END IF;
    RETURN NULL;
END;
$$;

DROP TRIGGER IF EXISTS on_like_change ON public.likes;
CREATE TRIGGER on_like_change
AFTER INSERT OR DELETE ON public.likes
FOR EACH ROW EXECUTE FUNCTION public.handle_like_change();

-- Contadores de Comentários + Notificação
CREATE OR REPLACE FUNCTION public.handle_comment_change()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_creator UUID;
    v_title TEXT;
BEGIN
    IF TG_OP = 'INSERT' THEN
        UPDATE public.videos SET comments_count = comments_count + 1 WHERE id = NEW.video_id
        RETURNING creator_id, title INTO v_creator, v_title;
        IF v_creator IS NOT NULL AND v_creator <> NEW.user_id THEN
            INSERT INTO public.notifications (user_id, actor_id, type, reference_id, message)
            VALUES (v_creator, NEW.user_id, 'comment', NEW.video_id, 'comentou em "' || left(v_title, 40) || '"');
        END IF;
        RETURN NEW;
    ELSIF TG_OP = 'DELETE' THEN
        UPDATE public.videos SET comments_count = GREATEST(0, comments_count - 1) WHERE id = OLD.video_id;
        RETURN OLD;
    END IF;
    RETURN NULL;
END;
$$;

DROP TRIGGER IF EXISTS on_comment_change ON public.comments;
CREATE TRIGGER on_comment_change
AFTER INSERT OR DELETE ON public.comments
FOR EACH ROW EXECUTE FUNCTION public.handle_comment_change();

-- Contadores de Seguidores + Notificação
CREATE OR REPLACE FUNCTION public.handle_follow_change()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
BEGIN
    IF TG_OP = 'INSERT' THEN
        UPDATE public.profiles SET following_count = following_count + 1 WHERE id = NEW.follower_id;
        UPDATE public.profiles SET followers_count = followers_count + 1 WHERE id = NEW.following_id;
        INSERT INTO public.notifications (user_id, actor_id, type, reference_id, message)
        VALUES (NEW.following_id, NEW.follower_id, 'follow', NEW.follower_id, 'começou a seguir você no NEXORA');
        RETURN NEW;
    ELSIF TG_OP = 'DELETE' THEN
        UPDATE public.profiles SET following_count = GREATEST(0, following_count - 1) WHERE id = OLD.follower_id;
        UPDATE public.profiles SET followers_count = GREATEST(0, followers_count - 1) WHERE id = OLD.following_id;
        RETURN OLD;
    END IF;
    RETURN NULL;
END;
$$;

DROP TRIGGER IF EXISTS on_follow_change ON public.followers;
CREATE TRIGGER on_follow_change
AFTER INSERT OR DELETE ON public.followers
FOR EACH ROW EXECUTE FUNCTION public.handle_follow_change();

-- Contador de Episódios da Série
CREATE OR REPLACE FUNCTION public.handle_episode_change()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
BEGIN
    IF TG_OP = 'INSERT' THEN
        UPDATE public.series SET total_episodes = total_episodes + 1, updated_at = NOW() WHERE id = NEW.series_id;
        RETURN NEW;
    ELSIF TG_OP = 'DELETE' THEN
        UPDATE public.series SET total_episodes = GREATEST(0, total_episodes - 1), updated_at = NOW() WHERE id = OLD.series_id;
        RETURN OLD;
    END IF;
    RETURN NULL;
END;
$$;

DROP TRIGGER IF EXISTS on_episode_change ON public.episodes;
CREATE TRIGGER on_episode_change
AFTER INSERT OR DELETE ON public.episodes
FOR EACH ROW EXECUTE FUNCTION public.handle_episode_change();

-- RPC segura para incrementar visualizações de vídeo
CREATE OR REPLACE FUNCTION public.increment_video_view(p_video_id UUID)
RETURNS VOID
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
BEGIN
    UPDATE public.videos SET views_count = views_count + 1 WHERE id = p_video_id;
END;
$$;

-- RPC segura para incrementar visualizações de série
CREATE OR REPLACE FUNCTION public.increment_series_view(p_series_id UUID)
RETURNS VOID
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
BEGIN
    UPDATE public.series SET views_count = views_count + 1 WHERE id = p_series_id;
END;
$$;
