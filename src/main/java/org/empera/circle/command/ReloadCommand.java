package org.empera.circle.command;

import org.bukkit.command.CommandSender;
import org.empera.circle.config.ReloadService;
import org.empera.circle.i18n.Messages;

public class ReloadCommand implements SubCommand {

    private final ReloadService reloadService;
    private final Messages messages;

    public ReloadCommand(ReloadService reloadService, Messages messages) {
        this.reloadService = reloadService;
        this.messages = messages;
    }

    @Override
    public String name() {
        return "reload";
    }

    @Override
    public String permission() {
        return "lastcircle.command.reload";
    }

    @Override
    public String usage() {
        return "";
    }

    @Override
    public boolean execute(CommandSender sender, String[] args) {
        reloadService.reloadAll();
        sender.sendMessage(messages.msg("reload.done"));
        return true;
    }
}
