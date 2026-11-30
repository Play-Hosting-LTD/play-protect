<p align="center">
  <img src="assets/banner.png" alt="Banner for Play Protect" width="100%" />
</p>

# What is Play Protect?

Play Protect is a TCP tunneling plugin/mod for Minecraft that routes traffic through Play Hosting's infrastructure, protecting your IP address and mitigating DDoS attacks.

Play Protect leverages the same DDoS Protection used by large servers such as Hoplite, Wynncraft, DonutSMP, Manacube, Lifesteal, Origin Realms, and Mineplex.

40+ Points of Presence across 21 locations in 6 continents, with up to 400TBPS of bandwidth capacity. 

It supports singleplayer worlds, self-hosted servers, proxies, and third-party hosted servers, protecting you along with your playerbase's IP addresses.

# What is a DDoS Attack?

A DDoS attack is when an attacker sends a lot of malicious internet traffic to your home or server, in an attempt to overload your internet connection and disconnect you.

Play Protect eliminates this risk by masking your IP address and tunneling all your traffic through Donut Shield.

# Setup Guide

Setting up Play Protect is easy! Download the jar for your platform of choice, and place it in your plugins/mods folder. 

On modded clients running single-player worlds, press escape with the mod active, and then press the Play Hosting logo. Then copy the IP and send it to your friends, and they will be able to connect! It's that simple.

On servers, add the plugin file to your servers plugins folder, and then type /tunnel to get the IP of your server. 

## Permissions

There is a single permission on the Paper plugin to allow you to see /tunnel, which is `playhosting.tunnel`. 

## Contributing

You'll need Java 25.

```sh
./gradlew build
```

- Test the plugin with `./gradlew :paper:runServer`
- Keep pull requests focused on one change
- Match the style of the surrounding code
- If you are going to contribute please avoid sending in junk AI-generated PR's.

## License

[AGPL-3.0](LICENSE)
