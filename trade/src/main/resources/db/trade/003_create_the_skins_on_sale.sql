CREATE TABLE IF NOT EXISTS trade_skins_on_sale (
    skin VARCHAR(191) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL PRIMARY KEY
);

DELETE FROM trade_next_skins;

DELETE FROM trade_skin_rotation;

INSERT IGNORE INTO trade_skins_on_sale (skin) VALUES
    ('weaponmechanics.skin.AK12.Cristal'),
    ('weaponmechanics.skin.remington887.Snow'),
    ('weaponmechanics.skin.SVT40.Cristal'),
    ('weaponmechanics.skin.benellinova.Halloween'),
    ('weaponmechanics.skin.CheytacM200.Halloween'),
    ('weaponmechanics.skin.CZ52.Halloween'),
    ('weaponmechanics.skin.L86A2.Halloween'),
    ('weaponmechanics.skin.MK48.gold'),
    ('weaponmechanics.skin.Uzi.Halloween'),
    ('weaponmechanics.skin.famas.aquarius'),
    ('weaponmechanics.skin.FNSCARH.aquarius');
