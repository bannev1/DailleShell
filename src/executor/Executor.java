package executor;

import java.util.ArrayList;
import exceptions.ArgumentError;
import exceptions.CommandFailed;
import exceptions.CommandNotFoundError;
import exceptions.SyntaxError;
import exceptions.ExitProgram;
import executor.commands.Registry;
import executor.commands.Result;
import parser.nodes.Node;
import parser.nodes.ValueNode;
import parser.nodes.CommandNode;
import tokens.Token;

public class Executor {
	private Node tree;

	public Executor(Node tree) {
		this.tree = tree;
	}

	// What executes the given Abstract Syntax Tree
	public void execute() throws SyntaxError, CommandNotFoundError, CommandFailed, ArgumentError, ExitProgram {
		// Execute program
		executeRecursively(tree);
	}

	// A recursive helper method for execute()
	// It recursively executes each operator
	private Result executeRecursively(Node currNode) throws SyntaxError, CommandNotFoundError, CommandFailed, ArgumentError, ExitProgram {
		// If null, raise error
		if (currNode == null) {
			throw new SyntaxError("Missing executable command");
		}
		
		// If just a command
		if (currNode instanceof CommandNode c) {
			// Determine if is a single number
			if (c.value.size() == 1) {
				Token curr = c.value.get(0);
				
				if (curr.type() == Token.Type.NUMBER) {
					// Return "executed" number
					return new Result(0, curr.text());
				}
			}

			// Otherwise execute
			Result result = executeCommands((CommandNode) currNode);
			
			// Output result
			if (result != null && result.output() != null) {
				IO.println(result.output());
			}
			
			return result;
		}

		Result left;
		Result right;

		// Else if need to parse a tree
		switch (currNode.value) {
			// If hit semicolon
			case Token.Type.SEMICOLON:
				return new Result(0, null);

			// If hit AND
			case Token.Type.AND:
				try {
					left = executeRecursively(currNode.leftNode);
				// If execution failed, consider as boolean false
				} catch (SyntaxError | CommandNotFoundError | CommandFailed err) {
					left = new Result(-1, err.getMessage());
				}
			
				// If left succeded, run right as well
				if (left.execResult() != 0) {
					return left;
				} else {
					try {
						right = executeRecursively(currNode.rightNode);
					// If execution failed, consider as boolean false
					} catch (SyntaxError | CommandNotFoundError | CommandFailed err) {
						right = new Result(-1, err.getMessage());
					}

					return right;
				}

			// If hit OR
			case Token.Type.OR:
				try {
					left = executeRecursively(currNode.leftNode);
				// If execution failed, consider as boolean false
				} catch (SyntaxError | CommandNotFoundError | CommandFailed err) {
					left = new Result(-1, err.getMessage());
				}
			
				// If left succeeded, just return left
				if (left.execResult() == 0) {
					return left;
				} else {
					try {
						right = executeRecursively(currNode.rightNode);
					// If execution failed, consider as boolean false
					} catch (SyntaxError | CommandNotFoundError | CommandFailed err) {
						right = new Result(-1, err.getMessage());
					}

					return right;
				}

			// If hit arithmetic operator
			case Token.Type.DIVIDE,
				Token.Type.MULTIPLY,
				Token.Type.ADD,
				Token.Type.SUBTRACT:
				// Get result of both sides
				left = executeRecursively(currNode.leftNode);
				right = executeRecursively(currNode.rightNode);

				double leftNum;
				double rightNum;

				// Try to get number equivalents
				try {
					leftNum = Double.parseDouble(left.output());
				} catch (NumberFormatException err) {
					// Otherwise just use execution result number
					leftNum = (double) left.execResult();
				}

				try {
					rightNum = Double.parseDouble(right.output());
				} catch (NumberFormatException err) {
					// Otherwise just use execution result number
					rightNum = (double) right.execResult();
				}

				double result = 0.0;

				// Execute appropriate operation
				switch (currNode.value) {
					case Token.Type.DIVIDE ->
						result = leftNum / rightNum;
					
					case Token.Type.MULTIPLY ->
						result = leftNum * rightNum;
					
					case Token.Type.ADD ->
						result = leftNum + rightNum;
					
					case Token.Type.SUBTRACT ->
						result = leftNum - rightNum;
				}

				return new Result(0, String.valueOf(result));
			
			// Otherwise throw error
			default:
				throw new SyntaxError("Operator processing resulted in logic error. Unrecognized operator `" + currNode.value.toString() + "`");
		}
	}

	// What executes CommandNode code
	private Result executeCommands(CommandNode cmdNode) throws SyntaxError, CommandNotFoundError, CommandFailed, ArgumentError, ExitProgram {
		ArrayList<Token> command = cmdNode.value;

		// Make sure at least one command
		if (command.size() == 0) {
			throw new SyntaxError("Commands Missing");
		}

		// Get keyword of command
		String keyword = command.get(0).text();

		// Get arguments following command
		ArrayList<String> arguments = new ArrayList<>();

		for (int i = 1; i < command.size(); i++) {
			arguments.add(command.get(i).text());
		}

		// Execute Registry
		return Registry.run(keyword, arguments);
	}

}
