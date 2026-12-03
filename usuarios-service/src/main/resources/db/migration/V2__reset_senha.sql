-- Recuperacao de senha: token temporario (em producao seria enviado por e-mail).
ALTER TABLE usuarios ADD COLUMN reset_token     VARCHAR(255);
ALTER TABLE usuarios ADD COLUMN reset_expira_em TIMESTAMP WITH TIME ZONE;
