const { S3Client, ListObjectsV2Command, DeleteObjectCommand } = require('@aws-sdk/client-s3');
const ambiente = require('./ambiente');

const PREFIXO_DE_TESTE = 'e2e-';

const cliente = new S3Client({
  endpoint: ambiente.imagens.endpoint,
  region: 'us-east-1',
  forcePathStyle: true,
  credentials: {
    accessKeyId: ambiente.imagens.chaveAcesso,
    secretAccessKey: ambiente.imagens.chaveSecreta,
  },
});

async function imagensDeTeste() {
  const nomes = [];
  let continuacao;
  do {
    const pagina = await cliente.send(new ListObjectsV2Command({
      Bucket: ambiente.imagens.bucket,
      Prefix: PREFIXO_DE_TESTE,
      ContinuationToken: continuacao,
    }));
    for (const objeto of pagina.Contents || []) {
      nomes.push(objeto.Key);
    }
    continuacao = pagina.NextContinuationToken;
  } while (continuacao);
  return nomes;
}

async function apagarImagensDeTeste() {
  const nomes = await imagensDeTeste();
  for (const nome of nomes) {
    if (!nome.startsWith(PREFIXO_DE_TESTE)) {
      throw new Error(`Objeto fora do prefixo de teste: ${nome}`);
    }
    await cliente.send(new DeleteObjectCommand({ Bucket: ambiente.imagens.bucket, Key: nome }));
  }
  return nomes.length;
}

async function existe(nome) {
  return (await imagensDeTeste()).includes(nome);
}

module.exports = { imagensDeTeste, apagarImagensDeTeste, existe, PREFIXO_DE_TESTE };
