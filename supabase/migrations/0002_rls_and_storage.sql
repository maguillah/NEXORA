-- ============================================================================
-- NEXORA - Migração 0002: Políticas de Segurança RLS e Storage Buckets
-- ============================================================================

-- Habilitar RLS em todas as tabelas
ALTER TABLE public.profiles ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.series ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.episodes ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.videos ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.likes ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.comments ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.followers ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.favorites ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.watch_history ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.notifications ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.reports ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.blocked_users ENABLE ROW LEVEL SECURITY;

-- ----------------------------------------------------------------------------
-- PROFILES
-- ----------------------------------------------------------------------------
CREATE POLICY "Perfis visíveis publicamente"
    ON public.profiles FOR SELECT
    USING (TRUE);

CREATE POLICY "Usuário cria o próprio perfil"
    ON public.profiles FOR INSERT
    TO authenticated
    WITH CHECK (auth.uid() = id);

CREATE POLICY "Usuário edita apenas o próprio perfil"
    ON public.profiles FOR UPDATE
    TO authenticated
    USING (auth.uid() = id)
    WITH CHECK (auth.uid() = id);

-- ----------------------------------------------------------------------------
-- VIDEOS
-- ----------------------------------------------------------------------------
CREATE POLICY "Vídeos publicados visíveis exceto usuários bloqueados"
    ON public.videos FOR SELECT
    USING (
        status = 'published'
        AND NOT EXISTS (
            SELECT 1 FROM public.blocked_users b
            WHERE b.blocker_id = auth.uid() AND b.blocked_id = videos.creator_id
        )
    );

CREATE POLICY "Criador publica seus próprios vídeos"
    ON public.videos FOR INSERT
    TO authenticated
    WITH CHECK (auth.uid() = creator_id);

CREATE POLICY "Criador edita apenas seus vídeos"
    ON public.videos FOR UPDATE
    TO authenticated
    USING (auth.uid() = creator_id)
    WITH CHECK (auth.uid() = creator_id);

CREATE POLICY "Criador remove apenas seus vídeos"
    ON public.videos FOR DELETE
    TO authenticated
    USING (auth.uid() = creator_id);

-- ----------------------------------------------------------------------------
-- LIKES
-- ----------------------------------------------------------------------------
CREATE POLICY "Curtidas visíveis publicamente"
    ON public.likes FOR SELECT
    USING (TRUE);

CREATE POLICY "Usuário curte apenas em seu nome"
    ON public.likes FOR INSERT
    TO authenticated
    WITH CHECK (auth.uid() = user_id);

CREATE POLICY "Usuário remove apenas a própria curtida"
    ON public.likes FOR DELETE
    TO authenticated
    USING (auth.uid() = user_id);

-- ----------------------------------------------------------------------------
-- COMMENTS
-- ----------------------------------------------------------------------------
CREATE POLICY "Comentários visíveis exceto usuários bloqueados"
    ON public.comments FOR SELECT
    USING (
        NOT EXISTS (
            SELECT 1 FROM public.blocked_users b
            WHERE b.blocker_id = auth.uid() AND b.blocked_id = comments.user_id
        )
    );

CREATE POLICY "Usuário autenticado comenta em seu nome"
    ON public.comments FOR INSERT
    TO authenticated
    WITH CHECK (auth.uid() = user_id);

CREATE POLICY "Autor remove apenas seu próprio comentário"
    ON public.comments FOR DELETE
    TO authenticated
    USING (auth.uid() = user_id);

-- ----------------------------------------------------------------------------
-- FOLLOWERS
-- ----------------------------------------------------------------------------
CREATE POLICY "Relações de seguidores visíveis publicamente"
    ON public.followers FOR SELECT
    USING (TRUE);

CREATE POLICY "Usuário segue apenas em seu nome"
    ON public.followers FOR INSERT
    TO authenticated
    WITH CHECK (auth.uid() = follower_id);

CREATE POLICY "Usuário deixa de seguir apenas por si"
    ON public.followers FOR DELETE
    TO authenticated
    USING (auth.uid() = follower_id);

-- ----------------------------------------------------------------------------
-- FAVORITES
-- ----------------------------------------------------------------------------
CREATE POLICY "Usuário vê apenas os próprios favoritos"
    ON public.favorites FOR SELECT
    TO authenticated
    USING (auth.uid() = user_id);

CREATE POLICY "Usuário adiciona aos próprios favoritos"
    ON public.favorites FOR INSERT
    TO authenticated
    WITH CHECK (auth.uid() = user_id);

CREATE POLICY "Usuário remove dos próprios favoritos"
    ON public.favorites FOR DELETE
    TO authenticated
    USING (auth.uid() = user_id);

-- ----------------------------------------------------------------------------
-- SERIES & EPISODES
-- ----------------------------------------------------------------------------
CREATE POLICY "Séries publicadas visíveis publicamente"
    ON public.series FOR SELECT
    USING (status = 'published' OR auth.uid() = creator_id);

CREATE POLICY "Criador cria séries em seu nome"
    ON public.series FOR INSERT
    TO authenticated
    WITH CHECK (auth.uid() = creator_id);

CREATE POLICY "Criador atualiza suas séries"
    ON public.series FOR UPDATE
    TO authenticated
    USING (auth.uid() = creator_id)
    WITH CHECK (auth.uid() = creator_id);

CREATE POLICY "Episódios visíveis de séries publicadas"
    ON public.episodes FOR SELECT
    USING (
        EXISTS (
            SELECT 1 FROM public.series s
            WHERE s.id = episodes.series_id
              AND (s.status = 'published' OR s.creator_id = auth.uid())
        )
    );

CREATE POLICY "Criador adiciona episódios na própria série"
    ON public.episodes FOR INSERT
    TO authenticated
    WITH CHECK (
        EXISTS (
            SELECT 1 FROM public.series s
            WHERE s.id = episodes.series_id AND s.creator_id = auth.uid()
        )
    );

-- ----------------------------------------------------------------------------
-- WATCH HISTORY
-- ----------------------------------------------------------------------------
CREATE POLICY "Usuário lê apenas o próprio histórico"
    ON public.watch_history FOR SELECT
    TO authenticated
    USING (auth.uid() = user_id);

CREATE POLICY "Usuário salva apenas o próprio histórico"
    ON public.watch_history FOR INSERT
    TO authenticated
    WITH CHECK (auth.uid() = user_id);

CREATE POLICY "Usuário atualiza apenas o próprio histórico"
    ON public.watch_history FOR UPDATE
    TO authenticated
    USING (auth.uid() = user_id)
    WITH CHECK (auth.uid() = user_id);

CREATE POLICY "Usuário limpa apenas o próprio histórico"
    ON public.watch_history FOR DELETE
    TO authenticated
    USING (auth.uid() = user_id);

-- ----------------------------------------------------------------------------
-- NOTIFICATIONS
-- ----------------------------------------------------------------------------
CREATE POLICY "Usuário lê apenas suas notificações"
    ON public.notifications FOR SELECT
    TO authenticated
    USING (auth.uid() = user_id);

CREATE POLICY "Usuário marca suas notificações como lidas"
    ON public.notifications FOR UPDATE
    TO authenticated
    USING (auth.uid() = user_id)
    WITH CHECK (auth.uid() = user_id);

-- ----------------------------------------------------------------------------
-- REPORTS (Denúncias)
-- ----------------------------------------------------------------------------
CREATE POLICY "Usuário vê apenas suas próprias denúncias"
    ON public.reports FOR SELECT
    TO authenticated
    USING (auth.uid() = reporter_id);

CREATE POLICY "Usuário autenticado envia denúncia em seu nome"
    ON public.reports FOR INSERT
    TO authenticated
    WITH CHECK (auth.uid() = reporter_id);

-- ----------------------------------------------------------------------------
-- BLOCKED USERS
-- ----------------------------------------------------------------------------
CREATE POLICY "Usuário vê apenas quem ele bloqueou"
    ON public.blocked_users FOR SELECT
    TO authenticated
    USING (auth.uid() = blocker_id);

CREATE POLICY "Usuário bloqueia apenas em seu nome"
    ON public.blocked_users FOR INSERT
    TO authenticated
    WITH CHECK (auth.uid() = blocker_id);

CREATE POLICY "Usuário desbloqueia apenas seus bloqueios"
    ON public.blocked_users FOR DELETE
    TO authenticated
    USING (auth.uid() = blocker_id);

-- ============================================================================
-- Storage Buckets e Políticas de Acesso (Vídeos, Capas e Avatares)
-- ============================================================================
INSERT INTO storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
VALUES
    ('videos', 'videos', TRUE, 104857600, ARRAY['video/mp4', 'video/quicktime', 'video/webm']),
    ('covers', 'covers', TRUE, 5242880, ARRAY['image/jpeg', 'image/png', 'image/webp']),
    ('avatars', 'avatars', TRUE, 5242880, ARRAY['image/jpeg', 'image/png', 'image/webp'])
ON CONFLICT (id) DO UPDATE SET
    public = EXCLUDED.public,
    file_size_limit = EXCLUDED.file_size_limit,
    allowed_mime_types = EXCLUDED.allowed_mime_types;

CREATE POLICY "Leitura pública de mídias NEXORA"
    ON storage.objects FOR SELECT
    USING (bucket_id IN ('videos', 'covers', 'avatars'));

CREATE POLICY "Upload autenticado na pasta do próprio usuário"
    ON storage.objects FOR INSERT
    TO authenticated
    WITH CHECK (
        bucket_id IN ('videos', 'covers', 'avatars')
        AND (storage.foldername(name))[1] = auth.uid()::TEXT
    );

CREATE POLICY "Remoção apenas pelo dono da mídia"
    ON storage.objects FOR DELETE
    TO authenticated
    USING (
        bucket_id IN ('videos', 'covers', 'avatars')
        AND (storage.foldername(name))[1] = auth.uid()::TEXT
    );
