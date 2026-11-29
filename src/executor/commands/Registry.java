package executor.commands;

import java.io.IOException;
import java.util.ArrayList;
import exceptions.CommandNotFoundError;
import exceptions.ExitProgram;
import exceptions.SyntaxError;
import executor.State;
import exceptions.ArgumentError;
import exceptions.CommandFailed;

public class Registry {
	public static Result run(String keyword, ArrayList<String> arguments) throws CommandNotFoundError, SyntaxError, ArgumentError, CommandFailed, ExitProgram {
		// List of all commands
		Command[] commandList = {
			new Go(),
			new Path(),
			new Exit(),
			new Create(),
			new Read(),
			new Rename(),
		};
		
		// Check built-ins, and prevent case sensing
		for (Command cmd : commandList) {
			if (cmd.keyword().equals(keyword.trim().toLowerCase())) {
				return cmd.run(arguments);
			}
		}

		// Check external/actual computer to see if already a command
		ArrayList<String> fullCommand = new ArrayList<>();
		fullCommand.add(keyword);  // System needs full command
		fullCommand.addAll(arguments);

		// Make sure our own output appears before the program's
		System.out.flush();

		try {
			Process process = new ProcessBuilder(fullCommand)
				.directory(State.cwd)  // Start at State's specified position
				.inheritIO()  // Gives the program our terminal (needed for vim)
				.start();

			// The exit status, gives number result
			int status = process.waitFor();

			return new Result(status, null);

		} catch (IOException err) {
			// The OS couldn't find or start it, so don't throw an error and just continue
		} catch (InterruptedException err) {
			Thread.currentThread().interrupt();  // So Java knows interrupted
			throw new CommandFailed("`" + keyword + "` was interrupted");
		}

		// If command not in found, then throw command not found
		throw new CommandNotFoundError("`" + keyword + "` not found");
	}
}
