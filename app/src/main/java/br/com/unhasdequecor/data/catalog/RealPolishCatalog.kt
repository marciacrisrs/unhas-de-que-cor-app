package br.com.unhasdequecor.data.catalog

import br.com.unhasdequecor.domain.model.RealPolish

/**
 * Esmaltes reais para o "Parecido com" do Resultado.
 *
 * Nomes e tons de referência tirados do simulador de cores do site da Risqué (risque.com.br/simulador),
 * lido em 15/12/2026. O tom é o da amostra do site, então é aproximado. Ficaram de fora as linhas de
 * glitter (Livre Pra Brilhar) e a base Couve Kale. Algumas coleções são de edição limitada e podem sair
 * de linha: confira antes de usar em divulgação ou parceria.
 */
object RealPolishCatalog {
    private const val RISQUE = "Risqué"

    val polishes: List<RealPolish> = listOf(
        RealPolish(id = "risque_comigo_ninguem_cobre", brand = RISQUE, name = "Comigo Ninguém Cobre", hex = 0xFFB4561E, collection = "Reinventando o Normal"),
        RealPolish(id = "risque_a_mar", brand = RISQUE, name = "A.mar", hex = 0xFF21566C, collection = null),
        RealPolish(id = "risque_se_solta_no_blues", brand = RISQUE, name = "Se Solta no Blues", hex = 0xFF638FC3, collection = null),
        RealPolish(id = "risque_look_do_dia_good_vibes", brand = RISQUE, name = "Look do Dia: Good Vibes", hex = 0xFFFF8FB9, collection = null),
        RealPolish(id = "risque_antes_sol_que_mal_iluminada", brand = RISQUE, name = "Antes Sol que Mal Iluminada", hex = 0xFFFF8E58, collection = null),
        RealPolish(id = "risque_roxo_sem_crise", brand = RISQUE, name = "Roxo Sem Crise", hex = 0xFFA382A9, collection = null),
        RealPolish(id = "risque_menta_liza", brand = RISQUE, name = "Menta.liza", hex = 0xFFB5E4D0, collection = null),
        RealPolish(id = "risque_sem_filtro", brand = RISQUE, name = "Sem Filtro", hex = 0xFF9D4400, collection = "Reinventando o Normal"),
        RealPolish(id = "risque_politicamente_colorida", brand = RISQUE, name = "Politicamente Colorida", hex = 0xFF560341, collection = "Reinventando o Normal"),
        RealPolish(id = "risque_padraozinho_para_quem", brand = RISQUE, name = "Padrãozinho Para Quem?", hex = 0xFFB21A28, collection = "Reinventando o Normal"),
        RealPolish(id = "risque_neon_gender", brand = RISQUE, name = "Neon Gender", hex = 0xFFDFDA56, collection = "Reinventando o Normal"),
        RealPolish(id = "risque_nao_me_rotule", brand = RISQUE, name = "Não Me Rotule", hex = 0xFF521C26, collection = "Reinventando o Normal"),
        RealPolish(id = "risque_geracao_ctrl_z", brand = RISQUE, name = "Geração CTRL Z", hex = 0xFF677586, collection = "Reinventando o Normal"),
        RealPolish(id = "risque_fora_da_caixinha", brand = RISQUE, name = "Fora da Caixinha", hex = 0xFF81AAC0, collection = "Reinventando o Normal"),
        RealPolish(id = "risque_oceano_azul", brand = RISQUE, name = "Oceano Azul", hex = 0xFF2B5C7E, collection = "Risqué Bio"),
        RealPolish(id = "risque_girassol", brand = RISQUE, name = "Girassol", hex = 0xFFFED081, collection = "Risqué Bio"),
        RealPolish(id = "risque_cha_verde", brand = RISQUE, name = "Chá Verde", hex = 0xFF6A8E84, collection = "Risqué Bio"),
        RealPolish(id = "risque_canela", brand = RISQUE, name = "Canela", hex = 0xFF8C2615, collection = "Risqué Bio"),
        RealPolish(id = "risque_rosa_do_himalaia", brand = RISQUE, name = "Rosa do Himalaia", hex = 0xFFCAA6AA, collection = "Risqué Bio"),
        RealPolish(id = "risque_pimenta_caiena", brand = RISQUE, name = "Pimenta Caiena", hex = 0xFF771913, collection = "Risqué Bio"),
        RealPolish(id = "risque_lirio_branco", brand = RISQUE, name = "Lírio Branco", hex = 0xFFF4F5F3, collection = "Risqué Bio"),
        RealPolish(id = "risque_cripto_rosa", brand = RISQUE, name = "Cripto Rosa", hex = 0xFFA34276, collection = "Nosso Metaverso"),
        RealPolish(id = "risque_meu_avatar_minhas_regras", brand = RISQUE, name = "Meu Avatar, Minhas Regras", hex = 0xFF567891, collection = "Nosso Metaverso"),
        RealPolish(id = "risque_on_e_roteando", brand = RISQUE, name = "On e Roteando", hex = 0xFFF0F3B2, collection = "Nosso Metaverso"),
        RealPolish(id = "risque_preconceito_flopou", brand = RISQUE, name = "Preconceito Flopou", hex = 0xFFE38B35, collection = "Nosso Metaverso"),
        RealPolish(id = "risque_hitou_na_nft", brand = RISQUE, name = "Hitou Na NFT", hex = 0xFFA31E45, collection = "Nosso Metaverso"),
        RealPolish(id = "risque_bloody_mary_vibes", brand = RISQUE, name = "Bloody Mary Vibes", hex = 0xFFC12417, collection = "Diamond Gel"),
        RealPolish(id = "risque_cosmo_the_city", brand = RISQUE, name = "Cosmo & The City", hex = 0xFFE1C0B9, collection = "Diamond Gel"),
        RealPolish(id = "risque_gin_sunset", brand = RISQUE, name = "Gin & Sunset", hex = 0xFF686F64, collection = "Diamond Gel"),
        RealPolish(id = "risque_meu_moscow_mule", brand = RISQUE, name = "Meu Moscow Mule", hex = 0xFFAF8592, collection = "Diamond Gel"),
        RealPolish(id = "risque_apartamento_20", brand = RISQUE, name = "Apartamento 20", hex = 0xFFB8ABC5, collection = null),
        RealPolish(id = "risque_cafe_no_central_perk", brand = RISQUE, name = "Café no Central Perk", hex = 0xFF4C3931, collection = null),
        RealPolish(id = "risque_how_you_doin", brand = RISQUE, name = "How You Doin?", hex = 0xFF81AAB2, collection = null),
        RealPolish(id = "risque_no_sofa_com_amigos", brand = RISQUE, name = "No Sofá com Amigos", hex = 0xFFB5714D, collection = null),
        RealPolish(id = "risque_o_taxi_da_phoebe", brand = RISQUE, name = "O Táxi da Phoebe", hex = 0xFFBDA061, collection = null),
        RealPolish(id = "risque_oh_my_god", brand = RISQUE, name = "Oh! My! God!", hex = 0xFFA64A36, collection = null),
        RealPolish(id = "risque_cancela_julgamentos", brand = RISQUE, name = "Cancela Julgamentos", hex = 0xFF3F1533, collection = null),
        RealPolish(id = "risque_preguica_de_padrao", brand = RISQUE, name = "Preguiça de Padrão", hex = 0xFFFF8B5C, collection = null),
        RealPolish(id = "risque_de_pacifico_so_o_oceano", brand = RISQUE, name = "De Pacífico Só o Oceano", hex = 0xFF4F6A89, collection = null),
        RealPolish(id = "risque_rosa_para_todes", brand = RISQUE, name = "Rosa para Todes", hex = 0xFFA83E61, collection = null),
        RealPolish(id = "risque_se_joga_no_bege", brand = RISQUE, name = "Se Joga no Bege", hex = 0xFF998073, collection = null),
        RealPolish(id = "risque_empode_rosa", brand = RISQUE, name = "Empode-Rosa", hex = 0xFFF5BFC8, collection = "K-POP Love"),
        RealPolish(id = "risque_noite_de_verao", brand = RISQUE, name = "Noite de Verão", hex = 0xFF7E1A59, collection = "K-POP Love"),
        RealPolish(id = "risque_sol_laranja_anima", brand = RISQUE, name = "Sol Laranja Anima", hex = 0xFFE02914, collection = null),
        RealPolish(id = "risque_preto_sepia", brand = RISQUE, name = "Preto Sépia", hex = 0xFF000000, collection = null),
        RealPolish(id = "risque_vermelho_cereja", brand = RISQUE, name = "Vermelho Cereja", hex = 0xFFA11F1C, collection = "Diamond Gel"),
        RealPolish(id = "risque_cha_branco", brand = RISQUE, name = "Chá Branco", hex = 0xFFF8FFE8, collection = "Diamond Gel"),
        RealPolish(id = "risque_poema", brand = RISQUE, name = "Poema", hex = 0xFF6B132A, collection = null),
        RealPolish(id = "risque_marshmallow_de_alfazema", brand = RISQUE, name = "Marshmallow De Alfazema", hex = 0xFF576489, collection = null),
        RealPolish(id = "risque_maritima", brand = RISQUE, name = "Marítima", hex = 0xFFDDB698, collection = null),
        RealPolish(id = "risque_licor", brand = RISQUE, name = "Licor", hex = 0xFF4D211F, collection = null),
        RealPolish(id = "risque_joia_das_aguas", brand = RISQUE, name = "Joia das Águas", hex = 0xFF756557, collection = null),
        RealPolish(id = "risque_escarlate", brand = RISQUE, name = "Escarlate", hex = 0xFF651821, collection = null),
        RealPolish(id = "risque_duna", brand = RISQUE, name = "Duna", hex = 0xFFCD918C, collection = null),
        RealPolish(id = "risque_antes_que_saturno_volte", brand = RISQUE, name = "Antes Que Saturno Volte", hex = 0xFFEE9785, collection = "Astrologia"),
        RealPolish(id = "risque_a_louca_dos_signos", brand = RISQUE, name = "A Louca Dos Signos", hex = 0xFF003236, collection = "Astrologia"),
        RealPolish(id = "risque_joga_astral_no_meu_mapa", brand = RISQUE, name = "Joga Astral No Meu Mapa", hex = 0xFFF9E0C7, collection = "Astrologia"),
        RealPolish(id = "risque_meu_horoscopo_do_dia", brand = RISQUE, name = "Meu Horóscopo Do Dia", hex = 0xFF765D41, collection = "Astrologia"),
        RealPolish(id = "risque_sambando_no_inferno_astral", brand = RISQUE, name = "Sambando No Inferno Astral", hex = 0xFFCA7778, collection = "Astrologia"),
        RealPolish(id = "risque_cafe_brasileiro", brand = RISQUE, name = "Café Brasileiro", hex = 0xFF72442D, collection = null),
        RealPolish(id = "risque_tamara", brand = RISQUE, name = "Tâmara", hex = 0xFFB02526, collection = null),
    )
}
