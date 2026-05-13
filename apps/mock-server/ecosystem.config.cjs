module.exports = {
  apps: [
    {
      name: 'mock-server',
      script: 'src/index.js',
      cwd: __dirname,
      instances: 1,
      autorestart: true,
      watch: false,
      max_memory_restart: '200M',
      env: {
        NODE_ENV: 'development',
        PORT: 29000,
      },
      env_production: {
        NODE_ENV: 'production',
        PORT: 29000,
      },
    },
  ],
}
